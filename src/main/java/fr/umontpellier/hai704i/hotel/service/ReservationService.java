package fr.umontpellier.hai704i.hotel.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import fr.umontpellier.hai704i.hotel.depot.OffreDepot;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Offre;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/**
 * Les règles de la réservation. Première version (A3) : pas encore d'authentification,
 * de clé d'idempotence ni d'ETag, ça vient en A5.
 */
@Service
public class ReservationService {

    private final OffreDepot offres;
    private final ReservationDepot reservations;

    public ReservationService(OffreDepot offres, ReservationDepot reservations) {
        this.offres = offres;
        this.reservations = reservations;
    }

    /** synchronized : deux demandes simultanées sur la même chambre ne peuvent pas passer toutes les deux. */
    public synchronized Reservation reserver(long offreId, String nom, String prenom,
                                             LocalDate arrivee, LocalDate depart) {
        // L'offre est citée DANS le corps : si elle n'existe pas, c'est le contenu de la demande
        // qui est mauvais (422), pas l'URI /reservations qui serait inconnue (404).
        Offre offre = offres.parId(offreId)
                .orElseThrow(() -> new DemandeInvalide("L'offre " + offreId + " n'existe pas"));
        if (!depart.isAfter(arrivee))
            throw new DemandeInvalide("La date de départ (" + depart + ") doit être après la date d'arrivée (" + arrivee + ")");
        if (arrivee.isBefore(offre.dispoDu()) || depart.isAfter(offre.dispoFin()))
            throw new DemandeInvalide("L'offre " + offreId + " n'est disponible que du "
                    + offre.dispoDu() + " au " + offre.dispoFin());
        boolean prise = reservations.pourOffre(offreId).stream().anyMatch(r -> r.chevauche(arrivee, depart));
        if (prise)
            throw new ChambreDejaReservee("L'offre " + offreId + " est déjà réservée sur une partie du séjour du "
                    + arrivee + " au " + depart);

        long nuits = ChronoUnit.DAYS.between(arrivee, depart);
        Reservation r = new Reservation("r-" + UUID.randomUUID().toString().substring(0, 8), offreId,
                nom, prenom, arrivee, depart, offre.prix() * nuits);
        reservations.enregistrer(r);
        return r;
    }

    public Reservation une(String id) {
        return reservations.parId(id).orElseThrow(() -> new ReservationIntrouvable(id));
    }
}
