package fr.umontpellier.hai704i.agence;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import fr.umontpellier.hai704i.agence.metier.Agence;
import fr.umontpellier.hai704i.agence.metier.Confirmation;
import fr.umontpellier.hai704i.agence.metier.HotelEnPanne;
import fr.umontpellier.hai704i.agence.metier.HotelRefuse;
import fr.umontpellier.hai704i.agence.metier.OffreHotel;
import fr.umontpellier.hai704i.agence.metier.OffreInconnue;
import fr.umontpellier.hai704i.agence.metier.ResultatRecherche;

/**
 * Le mode "ligne de commande" de l'agence (A4 à A6). Depuis l'A7, l'agence est un serveur :
 * ce Lanceur ne fait quelque chose que si on lance avec --cli (c'est ce que fait a6_pannes.sh).
 * Usage : java -jar target/agence-0.0.1-SNAPSHOT.jar --cli --spring.main.web-application-type=none [ville] [arrivee] [depart] [personnes]
 * Pour réserver en plus (A5) : --reserver=<idOffre> --hotel=<nom de l'hôtel> et éventuellement --cle=<clé>
 * Bonus E : ajouter --annuler pour annuler ensuite en suivant le lien "annuler" (deux fois, pour voir le lien disparaître)
 */
@Component
public class Lanceur implements ApplicationRunner {

    private final Agence agence;   // le métier : le Lanceur ne sait pas combien d'hôtels il y a, ni que c'est du HTTP

    public Lanceur(Agence agence) { this.agence = agence; }

    @Override
    public void run(ApplicationArguments args) {
        if (!args.containsOption("cli")) return;   // mode serveur : c'est AgenceController qui répond
        List<String> a = args.getNonOptionArgs();
        String ville = a.size() > 0 ? a.get(0) : "Montpellier";
        LocalDate arrivee = LocalDate.parse(a.size() > 1 ? a.get(1) : "2026-12-10");
        LocalDate depart = LocalDate.parse(a.size() > 2 ? a.get(2) : "2026-12-12");
        Integer personnes = a.size() > 3 ? Integer.valueOf(a.get(3)) : 2;

        System.out.println("Recherche : " + ville + ", du " + arrivee + " au " + depart + ", " + personnes + " personne(s)");
        long debut = System.currentTimeMillis();
        ResultatRecherche r = agence.chercher(ville, arrivee, depart, personnes);
        System.out.printf("%d hôtel(s) interrogé(s) en %.1f s%n", r.interroges(), (System.currentTimeMillis() - debut) / 1000.0);

        System.out.println(r.offres().size() + " offre(s) trouvée(s)");
        for (OffreHotel o : r.offres())
            System.out.printf("  [%s] #%d | %s (%s, %d*) | %d lit(s) | %.2f EUR/nuit%n",
                    o.source(), o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(), o.prixNuit());

        if (!r.echecs().isEmpty()) {
            System.out.println(r.echecs().size() + " hôtel(s) sans réponse exploitable :");
            for (ResultatRecherche.Echec e : r.echecs())
                System.out.println("  - " + e.hotel() + " : " + e.raison());
        }
        System.out.println("Code rendu par l'agence : " + switch (r.statut()) {
            case 200 -> r.echecs().isEmpty() ? "200 OK" : "200 OK (résultat partiel)";
            case 400 -> "400 Bad Request (les hôtels refusent la demande)";
            case 504 -> "504 Gateway Timeout (aucun hôtel n'a répondu à temps : problème en amont)";
            default -> "502 Bad Gateway (aucun hôtel n'a pu répondre : problème en amont)";
        });

        if (args.containsOption("reserver")) {
            long offreId = Long.parseLong(args.getOptionValues("reserver").get(0));
            // l'hôtel où réserver : celui donné en option, sinon celui de la première offre trouvée
            String hotel = args.containsOption("hotel") ? args.getOptionValues("hotel").get(0)
                    : r.offres().isEmpty() ? "?" : r.offres().get(0).source();
            // La clé vient de la ligne de commande (en A7 : du comparateur), sinon on en tire une au hasard.
            String cle = args.containsOption("cle") ? args.getOptionValues("cle").get(0) : UUID.randomUUID().toString();
            System.out.println("Réservation de l'offre #" + offreId + " chez " + hotel + " avec la clé " + cle);
            try {
                Confirmation c = agence.reserver(hotel, offreId, "Chanaud", "Leo", arrivee, depart, cle);
                System.out.println((c.rejeu() ? "REJEU reconnu : même réservation, rien de plus consommé -> " : "Réservation créée -> ")
                        + c.id() + " (" + c.prixTotal() + " EUR), version " + c.version() + ", adresse " + c.adresse());
                if (args.containsOption("annuler"))
                    for (int essai = 1; essai <= 2; essai++)
                        System.out.println("Annulation " + essai + " : " + (agence.annuler(hotel, c.adresse())
                                ? "lien \"annuler\" suivi, réservation annulée"
                                : "plus de lien \"annuler\", l'hôtel ne le propose plus"));
            } catch (HotelRefuse e) {
                System.out.println("REFUS : " + e.getMessage());
            } catch (HotelEnPanne | OffreInconnue e) {
                System.out.println("PANNE : " + e.getMessage());
            }
        }
    }
}
