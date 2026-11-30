package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** La ligne de la table RESERVATION. Comme OffreEntite, elle ne sort pas du paquetage depot. */
@Entity
@Table(name = "reservation")
class ReservationEntite {

    @Id
    private String id;
    private String agence;
    private String cle;
    @Column(name = "numero_version")   // notre version métier (ETag), pas le @Version de JPA
    private int version;
    private long offreId;
    private String nom;
    private String prenom;
    private LocalDate arrivee;
    private LocalDate depart;
    private double prixTotal;
    private boolean annulee;

    protected ReservationEntite() { }   // obligatoire pour JPA

    ReservationEntite(Reservation r) {
        id = r.id(); agence = r.agence(); cle = r.cle(); version = r.version(); offreId = r.offreId();
        nom = r.nom(); prenom = r.prenom(); arrivee = r.arrivee(); depart = r.depart(); prixTotal = r.prixTotal(); annulee = r.annulee();
    }

    Reservation versDomaine() {
        return new Reservation(id, agence, cle, version, offreId, nom, prenom, arrivee, depart, prixTotal, annulee);
    }
}
