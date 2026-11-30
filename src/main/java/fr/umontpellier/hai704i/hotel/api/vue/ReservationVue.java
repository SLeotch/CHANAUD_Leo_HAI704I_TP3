package fr.umontpellier.hai704i.hotel.api.vue;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/**
 * Ce qui REPART vers le client. Ne circulent pas : la clé d'idempotence et la version (elle sort dans l'en-tête ETag).
 * Bonus E : les liens dépendent de l'état. Une réservation CONFIRMEE propose "modifier" et "annuler",
 * une réservation ANNULEE ne les propose plus : le client découvre ce qu'il a encore le droit de faire.
 */
public record ReservationVue(String id, String agence, long offreId, Map<String, String> client,
                             LocalDate arrivee, LocalDate depart, double prixTotal, String devise,
                             String statut, Map<String, Lien> liens) {

    /** Un lien : où aller, et avec quelle méthode HTTP. */
    public record Lien(String href, String methode) { }

    public static ReservationVue depuis(Reservation r, String base) {
        String self = base + "/api/v1/reservations/" + r.id();
        Map<String, Lien> liens = new LinkedHashMap<>();
        liens.put("self", new Lien(self, "GET"));
        liens.put("offre", new Lien(base + "/api/v1/offres/" + r.offreId(), "GET"));
        if (!r.annulee()) {
            liens.put("modifier", new Lien(self, "PUT"));
            liens.put("annuler", new Lien(self, "DELETE"));
        }
        return new ReservationVue(r.id(), r.agence(), r.offreId(), Map.of("nom", r.nom(), "prenom", r.prenom()),
                r.arrivee(), r.depart(), r.prixTotal(), "EUR", r.annulee() ? "ANNULEE" : "CONFIRMEE", liens);
    }
}
