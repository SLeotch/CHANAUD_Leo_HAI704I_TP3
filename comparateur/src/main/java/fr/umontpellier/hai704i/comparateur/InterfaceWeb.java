package fr.umontpellier.hai704i.comparateur;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Bonus F : l'interface graphique, à la place de la Console. Même parcours que la CLI de l'A8
 * (chercher, voir, réserver, renvoyer la même demande, retrouver), et même couche client :
 * chaque méthode appelle le Comparateur, exactement comme Console. Aucune URL d'agence et aucun
 * appel HTTP ici : tout ça reste dans ClientAgence.
 * Pas d'état gardé côté serveur : ce dont on a besoin (offre, dates, clé) voyage dans les formulaires.
 */
@Controller
@Profile("web")
public class InterfaceWeb {

    private final Comparateur comparateur;

    public InterfaceWeb(Comparateur comparateur) { this.comparateur = comparateur; }

    /** 1 + 2 : le formulaire de recherche, et le tableau des offres si on a cherché. */
    @GetMapping("/")
    String chercher(@RequestParam(defaultValue = "Montpellier") String ville,
                    @RequestParam(defaultValue = "2026-12-10") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivee,
                    @RequestParam(defaultValue = "2026-12-12") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate depart,
                    @RequestParam(defaultValue = "2") int personnes,
                    @RequestParam(defaultValue = "false") boolean go, Model page) {
        page.addAttribute("ville", ville).addAttribute("arrivee", arrivee).addAttribute("depart", depart)
            .addAttribute("personnes", personnes).addAttribute("agences", comparateur.nomsAgences());
        if (go) {
            page.addAttribute("recherche", comparateur.chercher(ville, arrivee, depart, personnes));
            page.addAttribute("nuits", ChronoUnit.DAYS.between(arrivee, depart));
        }
        return "recherche";
    }

    /** 3 + 4 : réserver. La clé est tirée une fois ; le bouton « renvoyer » renvoie la MÊME clé. */
    @PostMapping("/reserver")
    String reserver(@RequestParam String agence, @RequestParam String offre,
                    @RequestParam String nom, @RequestParam String prenom,
                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivee,
                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate depart,
                    @RequestParam(required = false) String cle, Model page) {
        if (cle == null || cle.isBlank()) cle = UUID.randomUUID().toString();
        ClientAgence.Reservation r = comparateur.reserver(agence, offre, nom, prenom, arrivee, depart, cle);
        page.addAttribute("r", r.reservation()).addAttribute("rejeu", r.rejeu()).addAttribute("cle", cle)
            .addAttribute("offre", offre).addAttribute("agence", agence).addAttribute("agences", comparateur.nomsAgences());
        return "reservation";
    }

    /** 5 : retrouver une réservation par sa référence. */
    @GetMapping("/retrouver")
    String retrouver(@RequestParam String agence, @RequestParam String reference, Model page) {
        page.addAttribute("r", comparateur.reservation(agence, reference.trim()))
            .addAttribute("retrouvee", true).addAttribute("agence", agence).addAttribute("agences", comparateur.nomsAgences());
        return "reservation";
    }

    /** Une agence en panne ou qui refuse : même message que la CLI, mais affiché dans une page. */
    @ExceptionHandler(AgenceEnEchec.class)
    String echec(AgenceEnEchec e, Model page) {
        page.addAttribute("erreur", e.getMessage()).addAttribute("agences", comparateur.nomsAgences());
        return "erreur";
    }
}
