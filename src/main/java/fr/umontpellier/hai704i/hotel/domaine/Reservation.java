package fr.umontpellier.hai704i.hotel.domaine;

import java.time.LocalDate;

/** Une réservation, côté métier : aucune annotation HTTP ni JSON ici. */
public record Reservation(String id, long offreId, String nom, String prenom,
                          LocalDate arrivee, LocalDate depart, double prixTotal) {

    /** Deux séjours se chevauchent si [arrivee, depart[ et [a, d[ ont un jour en commun. */
    public boolean chevauche(LocalDate a, LocalDate d) {
        return arrivee.isBefore(d) && a.isBefore(depart);
    }
}
