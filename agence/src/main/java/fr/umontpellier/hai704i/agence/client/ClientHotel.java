package fr.umontpellier.hai704i.agence.client;

import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.HttpMethod;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import fr.umontpellier.hai704i.agence.metier.Confirmation;
import fr.umontpellier.hai704i.agence.metier.FournisseurOffres;
import fr.umontpellier.hai704i.agence.metier.HotelEnPanne;
import fr.umontpellier.hai704i.agence.metier.HotelRefuse;
import fr.umontpellier.hai704i.agence.metier.OffreHotel;
import fr.umontpellier.hai704i.agence.metier.ReservationHotel;

/**
 * Le transport : SEULE classe de l'agence qui parle HTTP à UN hôtel.
 * Elle traduit les exceptions de Spring en fautes de l'agence (HotelRefuse, HotelEnPanne).
 */
public class ClientHotel implements FournisseurOffres {

    private static final Logger log = LoggerFactory.getLogger(ClientHotel.class);

    private final RestClient client;
    private final String url;

    private final String nomHotel;

    /** Un ClientHotel par hôtel : c'est ConfigClients qui les fabrique à partir de la liste configurée (A6). */
    public ClientHotel(RestClient.Builder builder, String nomHotel, String url, Duration delai, String cleAgence) {
        this.nomHotel = nomHotel;
        this.url = url;
        this.client = builder
                .baseUrl(url)
                // l'agence se présente à chaque appel avec sa clé (A5) : Authorization: Bearer <cle>
                .defaultHeader("Authorization", "Bearer " + cleAgence)
                // délai pour se connecter ET délai pour lire la réponse (piège 3 de l'annexe)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    @Override
    public String nom() { return nomHotel; }

    @Override
    public List<OffreHotel> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        try {
            // toEntity (et pas body) : on récupère le statut et les en-têtes, pas seulement le corps
            ResponseEntity<PageOffresJson> reponse = client.get()
                    .uri(u -> u.path("/api/v1/offres")
                            .queryParamIfPresent("ville", Optional.ofNullable(ville))
                            .queryParamIfPresent("arrivee", Optional.ofNullable(arrivee))
                            .queryParamIfPresent("depart", Optional.ofNullable(depart))
                            .queryParamIfPresent("personnes", Optional.ofNullable(personnes))
                            .build())
                    .retrieve()
                    .toEntity(PageOffresJson.class);

            log.info("{} ({}) a répondu {} ({})", nomHotel, url, reponse.getStatusCode().value(),
                    reponse.getHeaders().getContentType());

            PageOffresJson page = reponse.getBody();
            if (page == null || page.elements() == null) return List.of();
            return page.elements().stream()
                    .map(o -> new OffreHotel(nomHotel, o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(), o.prixNuit()))
                    .toList();

        } catch (RestClientResponseException | ResourceAccessException e) {
            throw traduire(e);
        }
    }

    @Override
    public Confirmation reserver(long offreId, String nom, String prenom, LocalDate arrivee, LocalDate depart,
                                 String cleIdempotence) {
        try {
            ResponseEntity<ReservationJson> reponse = client.post()
                    .uri("/api/v1/reservations")
                    .header("Idempotency-Key", cleIdempotence)   // la clé est transmise telle quelle à l'hôtel
                    .body(new DemandeJson(offreId, nom, prenom, arrivee, depart))
                    .retrieve()
                    .toEntity(ReservationJson.class);

            // 201 = créée maintenant ; 200 = l'hôtel a reconnu la clé, rien de nouveau n'a été consommé
            boolean rejeu = reponse.getStatusCode().value() == 200;
            String adresse = reponse.getHeaders().getLocation() == null ? null : reponse.getHeaders().getLocation().toString();
            ReservationJson r = reponse.getBody();
            log.info("{} a répondu {} (Location: {}, ETag: {})", url, reponse.getStatusCode().value(),
                    adresse, reponse.getHeaders().getETag());
            return new Confirmation(r.id(), r.prixTotal(), adresse, reponse.getHeaders().getETag(), rejeu);

        } catch (RestClientResponseException | ResourceAccessException e) {
            throw traduire(e);
        }
    }

    @Override
    public ReservationHotel reservation(String id) {
        try {
            ReservationJson r = client.get().uri("/api/v1/reservations/{id}", id).retrieve().body(ReservationJson.class);
            String nom = r.client() == null ? null : r.client().nom();
            String prenom = r.client() == null ? null : r.client().prenom();
            return new ReservationHotel(r.id(), r.offreId(), nom, prenom, r.arrivee(), r.depart(), r.prixTotal());
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw traduire(e);
        }
    }

    /**
     * Bonus E : annuler en suivant les liens, sans construire d'URI.
     * On relit la réservation à l'adresse donnée par l'hôtel (Location), et on suit son lien "annuler"
     * avec la méthode qu'il indique. Pas de lien = l'hôtel dit que ce n'est plus possible : false.
     */
    @Override
    public boolean annuler(String adresse) {
        try {
            ReservationJson r = client.get().uri(URI.create(adresse)).retrieve().body(ReservationJson.class);
            ReservationJson.Lien lien = r.liens() == null ? null : r.liens().get("annuler");
            if (lien == null) return false;
            client.method(HttpMethod.valueOf(lien.methode())).uri(URI.create(lien.href())).retrieve().toBodilessEntity();
            return true;
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw traduire(e);
        }
    }

    /** LE seul endroit qui traduit les exceptions de Spring en fautes de l'agence. */
    private RuntimeException traduire(RuntimeException ex) {
        if (ex instanceof RestClientResponseException e) {
            // L'hôtel a RÉPONDU avec un code d'erreur
            int statut = e.getStatusCode().value();
            if (e.getStatusCode().is5xxServerError())
                return new HotelEnPanne(HotelEnPanne.Cause.ERREUR_SERVEUR, url + " a répondu " + statut);
            return new HotelRefuse(statut, raison(e));
        }
        // ResourceAccessException : l'hôtel n'a PAS répondu, trop lent ou personne au bout du fil (piège 4)
        Throwable cause = ((ResourceAccessException) ex).getMostSpecificCause();
        if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException)
            return new HotelEnPanne(HotelEnPanne.Cause.DELAI_DEPASSE, url + " n'a pas répondu à temps");
        return new HotelEnPanne(HotelEnPanne.Cause.INJOIGNABLE, url + " ne répond pas (" + cause.getClass().getSimpleName() + ")");
    }

    /** L'hôtel explique ses refus en problem+json (A3) : on lit son "detail". */
    private static String raison(RestClientResponseException e) {
        ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
        return (p != null && p.getDetail() != null) ? p.getDetail() : e.getStatusText();
    }
}
