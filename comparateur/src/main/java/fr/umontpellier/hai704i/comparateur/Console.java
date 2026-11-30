package fr.umontpellier.hai704i.comparateur;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * A8 : la CLI. Elle ne fait que dialoguer avec l'utilisateur : aucune URL, aucun code HTTP ici,
 * tout ça est dans ClientAgence. Elle passe par le Comparateur pour tout le reste.
 * Bonus F : en mode web (--spring.profiles.active=web), c'est InterfaceWeb qui remplace la console.
 */
@Component
@Profile("!web")
public class Console implements ApplicationRunner {

    private final Comparateur comparateur;
    private final Scanner clavier = new Scanner(System.in);

    // ce dont la console se souvient entre deux choix du menu
    private List<Comparateur.Ligne> dernieresOffres = List.of();
    private LocalDate arrivee, depart;
    private String derniereAgence, derniereReference, derniereOffre, derniereCle, dernierNom, dernierPrenom;

    public Console(Comparateur comparateur) { this.comparateur = comparateur; }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("Comparateur d'hôtels (agences : " + String.join(", ", comparateur.nomsAgences()) + ")");
        while (true) {
            System.out.println();
            System.out.println("1. Chercher des offres");
            System.out.println("2. Voir une offre");
            System.out.println("3. Réserver une offre");
            System.out.println("4. Renvoyer la dernière réservation (même clé)");
            System.out.println("5. Retrouver une réservation");
            System.out.println("0. Quitter");
            try {
                String choix = lire("Choix", "0");
                switch (choix) {
                    case "1" -> chercher();
                    case "2" -> voir();
                    case "3" -> reserver();
                    case "4" -> rejouer();
                    case "5" -> retrouver();
                    case "0" -> { System.out.println("Au revoir."); return; }
                    default -> System.out.println("Choix inconnu.");
                }
            } catch (AgenceEnEchec e) {
                System.out.println("Échec : " + e.getMessage());
            } catch (FinDeSaisie e) {   // Ctrl+D, ou fin d'un fichier donné en entrée
                System.out.println();
                System.out.println("Au revoir.");
                return;
            }
        }
    }

    private void chercher() {
        String ville = lire("Ville", "Montpellier");
        arrivee = date("Arrivée (AAAA-MM-JJ)", "2026-12-10");
        depart = date("Départ (AAAA-MM-JJ)", "2026-12-12");
        int personnes = entier("Personnes", 2);

        Comparateur.Recherche r = comparateur.chercher(ville, arrivee, depart, personnes);
        dernieresOffres = r.lignes();
        System.out.println(dernieresOffres.size() + " offre(s), de la moins chère à la plus chère :");
        for (int i = 0; i < dernieresOffres.size(); i++) {
            Comparateur.Ligne l = dernieresOffres.get(i);
            System.out.printf("  %2d) %8.2f EUR/nuit  %-8s %-11s %s, %d lit(s)%n", i + 1,
                    l.offre().prixNuit(), l.agence(), l.offre().id(), l.offre().hotel(), l.offre().lits());
        }
        if (!r.problemes().isEmpty()) {
            System.out.println("N'ont pas répondu :");
            r.problemes().forEach(p -> System.out.println("  - " + p));
        }
    }

    private void voir() {
        Comparateur.Ligne l = choisirOffre();
        if (l == null) return;
        long nuits = ChronoUnit.DAYS.between(arrivee, depart);
        System.out.println("Offre " + l.offre().id() + " vendue par " + l.agence());
        System.out.println("  " + l.offre().hotel() + " (" + l.offre().ville() + ", " + l.offre().etoiles() + " étoiles)");
        System.out.println("  " + l.offre().lits() + " lit(s), " + l.offre().prixNuit() + " EUR/nuit");
        System.out.printf("  du %s au %s : %d nuit(s), %.2f EUR au total%n", arrivee, depart, nuits, l.offre().prixNuit() * nuits);
    }

    private void reserver() {
        Comparateur.Ligne l = choisirOffre();
        if (l == null) return;
        dernierNom = lire("Nom", "Chanaud");
        dernierPrenom = lire("Prénom", "Leo");
        derniereAgence = l.agence();
        derniereOffre = l.offre().id();
        derniereCle = UUID.randomUUID().toString();   // une clé par demande : c'est elle qui protège du doublon
        envoyer();
    }

    /** Comme si la réponse s'était perdue : on renvoie EXACTEMENT la même demande, avec la même clé. */
    private void rejouer() {
        if (derniereCle == null) { System.out.println("Aucune réservation à renvoyer."); return; }
        envoyer();
    }

    private void envoyer() {
        System.out.println("Envoi à " + derniereAgence + " (clé " + derniereCle + ")...");
        ClientAgence.Reservation r = comparateur.reserver(derniereAgence, derniereOffre, dernierNom, dernierPrenom,
                arrivee, depart, derniereCle);
        derniereReference = r.reservation().id();
        System.out.println((r.rejeu() ? "Déjà enregistrée, rien de nouveau n'a été réservé : " : "Réservation confirmée : ")
                + derniereReference + " chez " + r.reservation().agence() + ", " + r.reservation().prixTotal() + " EUR");
    }

    private void retrouver() {
        String agence = lire("Agence", derniereAgence != null ? derniereAgence : comparateur.nomsAgences().get(0));
        String reference = lire("Référence", derniereReference != null ? derniereReference : "");
        ReservationJson r = comparateur.reservation(agence, reference);
        System.out.println("Réservation " + r.id() + " chez " + r.agence());
        System.out.println("  au nom de " + r.prenom() + " " + r.nom() + ", du " + r.arrivee() + " au " + r.depart()
                + ", " + r.prixTotal() + " EUR");
    }

    // --- petites aides de saisie ---

    /** Plus rien à lire au clavier. */
    private static class FinDeSaisie extends RuntimeException { }

    private Comparateur.Ligne choisirOffre() {
        if (dernieresOffres.isEmpty()) { System.out.println("Faites d'abord une recherche (1)."); return null; }
        int n = entier("Numéro de l'offre", 1);
        if (n < 1 || n > dernieresOffres.size()) { System.out.println("Pas d'offre n°" + n + "."); return null; }
        return dernieresOffres.get(n - 1);
    }

    /** Lit une ligne ; Entrée seule = la valeur par défaut entre crochets. Fin de l'entrée = on quitte. */
    private String lire(String question, String defaut) {
        System.out.print(question + (defaut.isEmpty() ? "" : " [" + defaut + "]") + " : ");
        if (!clavier.hasNextLine()) throw new FinDeSaisie();
        String s = clavier.nextLine().trim();
        return s.isEmpty() ? defaut : s;
    }

    private LocalDate date(String question, String defaut) {
        while (true) {
            try { return LocalDate.parse(lire(question, defaut)); }
            catch (DateTimeParseException e) { System.out.println("Date attendue au format AAAA-MM-JJ."); }
        }
    }

    private int entier(String question, int defaut) {
        while (true) {
            try { return Integer.parseInt(lire(question, String.valueOf(defaut))); }
            catch (NumberFormatException e) { System.out.println("Nombre attendu."); }
        }
    }
}
