package fr.umontpellier.hai704i.hotel.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Les règles. Ne connaît ni HTTP ni la base. */
@Service
public class OffreService {

    private final OffreDepot depot;

    public OffreService(OffreDepot depot) { this.depot = depot; }   // injection par constructeur

    public List<Offre> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        return depot.toutes().stream()
                .filter(o -> o.convient(ville, arrivee, depart, personnes))
                .toList();
    }

    public Offre une(long id) {
        return depot.parId(id).orElseThrow(() -> new OffreIntrouvable(id));
    }
}
