package fr.umontpellier.hai704i.agence;

import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import fr.umontpellier.hai704i.agence.metier.FournisseurOffres;
import fr.umontpellier.hai704i.agence.metier.HotelEnPanne;
import fr.umontpellier.hai704i.agence.metier.HotelRefuse;
import fr.umontpellier.hai704i.agence.metier.OffreHotel;

/**
 * Lancé automatiquement par Spring au démarrage.
 * Usage : java -jar target/agence-0.0.1-SNAPSHOT.jar [ville] [arrivee] [depart] [personnes]
 */
@Component
public class Lanceur implements ApplicationRunner {

    private final FournisseurOffres hotel;   // l'interface : le Lanceur ne sait pas que c'est du HTTP

    public Lanceur(FournisseurOffres hotel) { this.hotel = hotel; }

    @Override
    public void run(ApplicationArguments args) {
        List<String> a = args.getNonOptionArgs();
        String ville = a.size() > 0 ? a.get(0) : "Montpellier";
        LocalDate arrivee = LocalDate.parse(a.size() > 1 ? a.get(1) : "2026-12-10");
        LocalDate depart = LocalDate.parse(a.size() > 2 ? a.get(2) : "2026-12-12");
        Integer personnes = a.size() > 3 ? Integer.valueOf(a.get(3)) : 2;

        System.out.println("Recherche : " + ville + ", du " + arrivee + " au " + depart + ", " + personnes + " personne(s)");
        try {
            List<OffreHotel> offres = hotel.chercher(ville, arrivee, depart, personnes);
            System.out.println(offres.size() + " offre(s) trouvée(s)");
            for (OffreHotel o : offres)
                System.out.printf("  #%d | %s (%s, %d*) | %d lit(s) | %.2f EUR/nuit%n",
                        o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(), o.prixNuit());
        } catch (HotelRefuse e) {
            System.out.println("REFUS : " + e.getMessage());
        } catch (HotelEnPanne e) {
            System.out.println("PANNE : " + e.getMessage());
        }
    }
}
