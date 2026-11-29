package fr.umontpellier.hai704i.agence.api;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import fr.umontpellier.hai704i.agence.ConfigAgence;
import fr.umontpellier.hai704i.agence.metier.Agence;
import fr.umontpellier.hai704i.agence.metier.Confirmation;
import fr.umontpellier.hai704i.agence.metier.OffreInconnue;
import fr.umontpellier.hai704i.agence.metier.ReservationHotel;
import fr.umontpellier.hai704i.agence.metier.ResultatRecherche;

/**
 * A7 : l'API REST de l'agence, pour le comparateur.
 * Côté comparateur, l'agence est un SERVEUR ; côté hôtels, elle reste un CLIENT (ClientHotel).
 */
@RestController
@RequestMapping("/api/v1")
public class AgenceController {

    // Ce que l'agence publie. Pas de prixNuit de l'hôtel : seulement le prix AVEC la marge.
    record OffreVue(String id, String hotel, String ville, int etoiles, int lits, double prixNuit) { }
    record EchecVue(String hotel, String raison) { }
    record RechercheVue(String agence, List<OffreVue> offres, List<EchecVue> echecs) { }

    record DemandeVue(String offre, String nom, String prenom, LocalDate arrivee, LocalDate depart) { }
    record ReservationVue(String agence, String id, String hotel, String nom, String prenom,
                          LocalDate arrivee, LocalDate depart, double prixTotal) { }

    private final Agence agence;
    private final String nomAgence;

    public AgenceController(Agence agence, ConfigAgence config) {
        this.agence = agence;
        this.nomAgence = config.nom();
    }

    @GetMapping("/offres")
    public ResponseEntity<RechercheVue> chercher(@RequestParam(required = false) String ville,
                                                 @RequestParam(required = false) LocalDate arrivee,
                                                 @RequestParam(required = false) LocalDate depart,
                                                 @RequestParam(required = false) Integer personnes) {
        ResultatRecherche r = agence.chercher(ville, arrivee, depart, personnes);
        List<OffreVue> offres = r.offres().stream()
                // l'identifiant = nom de l'hôtel + ":" + id chez l'hôtel, car deux hôtels ont tous les deux une offre 1
                .map(o -> new OffreVue(o.source() + ":" + o.id(), o.hotel(), o.ville(), o.etoiles(), o.lits(),
                        agence.prixPublie(o.prixNuit())))
                .toList();
        List<EchecVue> echecs = r.echecs().stream().map(e -> new EchecVue(e.hotel(), e.raison())).toList();
        // le code calculé en A6 : 200 (même partiel), ou 502/504 si aucun hôtel n'a répondu
        return ResponseEntity.status(r.statut()).body(new RechercheVue(nomAgence, offres, echecs));
    }

    @PostMapping("/reservations")
    public ResponseEntity<ReservationVue> reserver(@RequestHeader("Idempotency-Key") String cle,
                                                   @RequestBody DemandeVue d) {
        // on redécoupe l'identifiant "hotel-a:1" pour savoir à quel hôtel réserver
        String[] ref = decouper(d.offre());
        long offreId;
        try {
            offreId = Long.parseLong(ref[1]);
        } catch (NumberFormatException e) {
            throw new OffreInconnue("identifiant d'offre invalide : " + d.offre());
        }

        // la clé du comparateur est transmise TELLE QUELLE à l'hôtel (propagation, A5.2 point 3)
        Confirmation c = agence.reserver(ref[0], offreId, d.nom(), d.prenom(), d.arrivee(), d.depart(), cle);
        String id = ref[0] + ":" + c.id();
        ReservationVue vue = new ReservationVue(nomAgence, id, ref[0], d.nom(), d.prenom(), d.arrivee(), d.depart(),
                agence.prixPublie(c.prixTotal()));
        // même logique que l'hôtel : 201 si créée, 200 si c'est un rejeu, et Location donne son adresse chez l'agence
        return ResponseEntity.status(c.rejeu() ? 200 : 201)
                .location(URI.create("/api/v1/reservations/" + id))
                .body(vue);
    }

    /** A8 : retrouver une réservation, par l'identifiant que l'agence a donné ("hotel-a:r-1234abcd"). */
    @GetMapping("/reservations/{id}")
    public ReservationVue reservation(@PathVariable String id) {
        String[] ref = decouper(id);
        ReservationHotel r = agence.reservation(ref[0], ref[1]);
        return new ReservationVue(nomAgence, id, ref[0], r.nom(), r.prenom(), r.arrivee(), r.depart(),
                agence.prixPublie(r.prixTotal()));
    }

    /** "hotel-a:1" -> ["hotel-a", "1"] */
    private static String[] decouper(String id) {
        int deuxPoints = id == null ? -1 : id.lastIndexOf(':');
        if (deuxPoints < 0) throw new OffreInconnue("identifiant invalide : " + id);
        return new String[] { id.substring(0, deuxPoints), id.substring(deuxPoints + 1) };
    }
}
