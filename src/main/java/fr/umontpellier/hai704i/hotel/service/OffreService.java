package fr.umontpellier.hai704i.hotel.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** Les règles. Ne connaît ni HTTP ni la base. */
@Service
public class OffreService {

    private final OffreDepot depot;
    private final ReservationDepot reservations;

    public OffreService(OffreDepot depot, ReservationDepot reservations) {   // injection par constructeur
        this.depot = depot;
        this.reservations = reservations;
    }

    public List<Offre> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        if (arrivee != null && depart != null && !depart.isAfter(arrivee))
            throw new CriteresInvalides("La date de départ (" + depart + ") doit être après la date d'arrivée (" + arrivee + ")");
        if (personnes != null && personnes < 1)
            throw new CriteresInvalides("Le nombre de personnes doit être au moins 1 (reçu : " + personnes + ")");
        return depot.toutes().stream()
                .filter(o -> o.convient(ville, arrivee, depart, personnes))
                .filter(o -> arrivee == null || depart == null || libre(o.id(), arrivee, depart))
                .toList();
    }

    /** Une offre déjà réservée sur ces nuits ne doit plus être proposée (le bug de mon TP2, A5 !). */
    private boolean libre(long offreId, LocalDate arrivee, LocalDate depart) {
        return reservations.pourOffre(offreId).stream().noneMatch(r -> r.chevauche(arrivee, depart));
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
