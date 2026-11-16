package fr.umontpellier.hai704i.hotel.depot.memoire;

import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Échafaudage en mémoire, remplacé par JPA en A8. */
@Repository
public class OffreDepotMemoire implements OffreDepot {

    private final Map<Long, Offre> offres = new LinkedHashMap<>();

    public OffreDepotMemoire() {
        LocalDate d = LocalDate.of(2026, 12, 1), f = LocalDate.of(2027, 3, 31);
        ajouter(new Offre(1, "Hôtel du Peyrou", "Montpellier", 3, 2, d, f, 89.00));
        ajouter(new Offre(2, "Hôtel du Peyrou", "Montpellier", 3, 4, d, f, 139.00));
        ajouter(new Offre(3, "Hôtel du Peyrou", "Montpellier", 3, 1, d, f, 59.00));
    }

    private void ajouter(Offre o) { offres.put(o.id(), o); }

    @Override public List<Offre> toutes() { return List.copyOf(offres.values()); }

    @Override public Optional<Offre> parId(long id) { return Optional.ofNullable(offres.get(id)); }
}
