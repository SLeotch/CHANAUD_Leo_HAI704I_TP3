package fr.umontpellier.hai704i.hotel.domaine;

import java.time.LocalDate;

/**
 * Une réservation, côté métier : aucune annotation HTTP ni JSON ici.
 * agence : qui l'a faite. cle : sa clé d'idempotence. version : +1 à chaque modification (sert à l'ETag).
 * annulee (bonus E) : une réservation annulée reste consultable, mais ne bloque plus la chambre.
 */
public record Reservation(String id, String agence, String cle, int version, long offreId,
                          String nom, String prenom, LocalDate arrivee, LocalDate depart, double prixTotal,
                          boolean annulee) {

    /** Deux séjours se chevauchent si [arrivee, depart[ et [a, d[ ont une nuit en commun. */
    public boolean chevauche(LocalDate a, LocalDate d) {
        return arrivee.isBefore(d) && a.isBefore(depart);
    }

    /** La même réservation, modifiée : la version augmente, donc l'ETag change. */
    public Reservation modifiee(String nom, String prenom, LocalDate arrivee, LocalDate depart, double prixTotal) {
        return new Reservation(id, agence, cle, version + 1, offreId, nom, prenom, arrivee, depart, prixTotal, false);
    }

    /** La même réservation, annulée. La version augmente aussi : son état a changé. */
    public Reservation annulation() {
        return new Reservation(id, agence, cle, version + 1, offreId, nom, prenom, arrivee, depart, prixTotal, true);
    }
}
