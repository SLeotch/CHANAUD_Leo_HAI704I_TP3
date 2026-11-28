package fr.umontpellier.hai704i.agence.client;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import fr.umontpellier.hai704i.agence.metier.FournisseurOffres;
import fr.umontpellier.hai704i.agence.metier.HotelEnPanne;
import fr.umontpellier.hai704i.agence.metier.HotelRefuse;
import fr.umontpellier.hai704i.agence.metier.OffreHotel;

/**
 * Le transport : SEULE classe de l'agence qui parle HTTP à l'hôtel.
 * Elle traduit les exceptions de Spring en fautes de l'agence (HotelRefuse, HotelEnPanne).
 */
@Component
public class ClientHotel implements FournisseurOffres {

    private static final Logger log = LoggerFactory.getLogger(ClientHotel.class);

    private final RestClient client;
    private final String url;

    /** Injection par constructeur : Spring fournit le Builder et lit l'URL et le délai dans application.properties. */
    public ClientHotel(RestClient.Builder builder,
                       @Value("${hotel.url}") String url,
                       @Value("${hotel.delai-ms}") long delaiMs) {
        this.url = url;
        Duration delai = Duration.ofMillis(delaiMs);
        this.client = builder
                .baseUrl(url)
                // délai pour se connecter ET délai pour lire la réponse (piège 3 de l'annexe)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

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

            log.info("{} a répondu {} ({})", url, reponse.getStatusCode().value(),
                    reponse.getHeaders().getContentType());

            PageOffresJson page = reponse.getBody();
            if (page == null || page.elements() == null) return List.of();
            return page.elements().stream()
                    .map(o -> new OffreHotel(o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(), o.prixNuit()))
                    .toList();

        } catch (RestClientResponseException e) {
            // L'hôtel a RÉPONDU avec un code d'erreur
            int statut = e.getStatusCode().value();
            if (e.getStatusCode().is5xxServerError())
                throw new HotelEnPanne(HotelEnPanne.Cause.ERREUR_SERVEUR, url + " a répondu " + statut);
            throw new HotelRefuse(statut, raison(e));

        } catch (ResourceAccessException e) {
            // L'hôtel n'a PAS répondu : trop lent, ou personne au bout du fil (piège 4 de l'annexe)
            Throwable cause = e.getMostSpecificCause();
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException)
                throw new HotelEnPanne(HotelEnPanne.Cause.DELAI_DEPASSE, url + " n'a pas répondu à temps");
            throw new HotelEnPanne(HotelEnPanne.Cause.INJOIGNABLE, url + " ne répond pas (" + cause.getClass().getSimpleName() + ")");
        }
    }

    /** L'hôtel explique ses refus en problem+json (A3) : on lit son "detail". */
    private static String raison(RestClientResponseException e) {
        ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
        return (p != null && p.getDetail() != null) ? p.getDetail() : e.getStatusText();
    }
}
