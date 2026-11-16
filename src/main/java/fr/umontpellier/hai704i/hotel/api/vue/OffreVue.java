package fr.umontpellier.hai704i.hotel.api.vue;

import java.time.LocalDate;
import java.util.Map;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Ce qui circule sur le réseau : pas de détail de stockage, des liens en plus. */
public record OffreVue(long id,
                       String hotel,
                       String ville,
                       int etoiles,
                       int lits,
                       LocalDate disponibleDu,
                       LocalDate disponibleAu,
                       double prixNuit,
                       String devise,
                       Map<String, String> liens) {

    public static OffreVue depuis(Offre o, String base) {
        String self = base + "/api/v1/offres/" + o.id();
        return new OffreVue(o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(),
                o.dispoDu(), o.dispoFin(), o.prix(), "EUR",
                Map.of("self", self, "photo", self + "/photo"));
    }
}
