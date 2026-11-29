package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import fr.umontpellier.hai704i.hotel.domaine.Offre;

/** La ligne de la table OFFRE. Ne sort jamais du paquetage depot : le reste du code ne voit que Offre. */
@Entity
@Table(name = "offre")
class OffreEntite {

    @Id
    private long id;
    private String hotel;
    private String ville;
    private int etoiles;
    private int lits;
    private LocalDate dispoDu;
    private LocalDate dispoFin;
    private double prix;

    protected OffreEntite() { }   // obligatoire pour JPA

    OffreEntite(Offre o) {
        id = o.id(); hotel = o.hotel(); ville = o.ville(); etoiles = o.etoiles(); lits = o.lits();
        dispoDu = o.dispoDu(); dispoFin = o.dispoFin(); prix = o.prix();
    }

    Offre versDomaine() {
        return new Offre(id, hotel, ville, etoiles, lits, dispoDu, dispoFin, prix);
    }
}
