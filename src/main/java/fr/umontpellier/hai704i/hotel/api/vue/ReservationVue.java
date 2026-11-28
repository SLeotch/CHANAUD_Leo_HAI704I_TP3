package fr.umontpellier.hai704i.hotel.api.vue;

import java.time.LocalDate;
import java.util.Map;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Ce qui REPART vers le client : la réservation et ses liens. */
public record ReservationVue(String id, long offreId, Map<String, String> client,
                             LocalDate arrivee, LocalDate depart, double prixTotal, String devise,
                             Map<String, String> liens) {

    public static ReservationVue depuis(Reservation r, String base) {
        return new ReservationVue(r.id(), r.offreId(), Map.of("nom", r.nom(), "prenom", r.prenom()),
                r.arrivee(), r.depart(), r.prixTotal(), "EUR",
                Map.of("self", base + "/api/v1/reservations/" + r.id(),
                       "offre", base + "/api/v1/offres/" + r.offreId()));
    }
}
