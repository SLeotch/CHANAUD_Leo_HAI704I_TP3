package fr.umontpellier.hai704i.hotel.api.vue;

import java.time.LocalDate;
import java.util.Map;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Ce qui REPART vers le client. Ne circulent pas : la clé d'idempotence et la version (elle sort dans l'en-tête ETag). */
public record ReservationVue(String id, String agence, long offreId, Map<String, String> client,
                             LocalDate arrivee, LocalDate depart, double prixTotal, String devise,
                             Map<String, String> liens) {

    public static ReservationVue depuis(Reservation r, String base) {
        return new ReservationVue(r.id(), r.agence(), r.offreId(), Map.of("nom", r.nom(), "prenom", r.prenom()),
                r.arrivee(), r.depart(), r.prixTotal(), "EUR",
                Map.of("self", base + "/api/v1/reservations/" + r.id(),
                       "offre", base + "/api/v1/offres/" + r.offreId()));
    }
}
