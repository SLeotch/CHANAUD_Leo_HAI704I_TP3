package fr.umontpellier.hai704i.comparateur;

import java.time.Duration;
import java.time.LocalDate;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Parle HTTP à UNE agence. Comme ClientHotel côté agence, mais un niveau au-dessus. */
class ClientAgence {

    private final String nom;
    private final String url;
    private final RestClient client;

    ClientAgence(RestClient.Builder builder, String nom, String url, Duration delai) {
        this.nom = nom;
        this.url = url;
        this.client = builder.baseUrl(url)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect()
                        .build(HttpClientSettings.defaults().withTimeouts(delai, delai)))
                .build();
    }

    String nom() { return nom; }

    /** Lève AgenceEnEchec avec un message lisible si l'agence ne répond pas ou répond une erreur. */
    RechercheJson chercher(String ville, LocalDate arrivee, LocalDate depart, int personnes) {
        try {
            return client.get()
                    .uri(u -> u.path("/api/v1/offres").queryParam("ville", ville).queryParam("arrivee", arrivee)
                            .queryParam("depart", depart).queryParam("personnes", personnes).build())
                    .retrieve()
                    .body(RechercheJson.class);
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw new AgenceEnEchec(raison(e));
        }
    }

    /** Le résultat d'une réservation : rejeu = true si l'agence a reconnu la clé (elle a répondu 200 et pas 201). */
    record Reservation(ReservationJson reservation, boolean rejeu) { }

    /** La clé d'idempotence vient du comparateur et part jusqu'à l'hôtel (l'agence la transmet). */
    Reservation reserver(DemandeJson demande, String cle) {
        try {
            ResponseEntity<ReservationJson> r = client.post().uri("/api/v1/reservations")
                    .header("Idempotency-Key", cle)
                    .body(demande)
                    .retrieve()
                    .toEntity(ReservationJson.class);
            return new Reservation(r.getBody(), r.getStatusCode().value() == 200);
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw new AgenceEnEchec(raison(e));
        }
    }

    /** A8 : retrouver une réservation par la référence que l'agence a donnée. */
    ReservationJson reservation(String id) {
        try {
            return client.get().uri("/api/v1/reservations/{id}", id).retrieve().body(ReservationJson.class);
        } catch (RestClientResponseException | ResourceAccessException e) {
            throw new AgenceEnEchec(raison(e));
        }
    }

    private String raison(RuntimeException ex) {
        if (ex instanceof RestClientResponseException e) {
            ProblemDetail p = e.getResponseBodyAs(ProblemDetail.class);
            String detail = (p != null && p.getDetail() != null) ? " : " + p.getDetail() : "";
            return url + " a répondu " + e.getStatusCode().value() + detail;
        }
        return url + " ne répond pas (" + ((ResourceAccessException) ex).getMostSpecificCause().getClass().getSimpleName() + ")";
    }
}
