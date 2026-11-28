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
        if (arrivee != null && depart != null && !depart.isAfter(arrivee))
            throw new CriteresInvalides("La date de départ (" + depart + ") doit être après la date d'arrivée (" + arrivee + ")");
        if (personnes != null && personnes < 1)
            throw new CriteresInvalides("Le nombre de personnes doit être au moins 1 (reçu : " + personnes + ")");
        return depot.toutes().stream()
                .filter(o -> o.convient(ville, arrivee, depart, personnes))
                .toList();
    }

    public Offre une(long id) {
        return depot.parId(id).orElseThrow(() -> new OffreIntrouvable(id));
    }

    /** La photo n'existe pas sans son offre : on vérifie d'abord l'offre (404 « offre »), puis la photo. */
    public byte[] photo(long id) {
        une(id);
        return depot.photo(id).orElseThrow(() -> new PhotoIntrouvable(id));
    }
}
