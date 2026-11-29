package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import jakarta.validation.Valid;
import fr.umontpellier.hai704i.hotel.api.vue.DemandeReservation;
import fr.umontpellier.hai704i.hotel.api.vue.ReservationVue;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import fr.umontpellier.hai704i.hotel.service.ReservationService;

/**
 * Traduit HTTP <-> appels du service. Aucune règle métier, aucun try/catch : les fautes vont à GestionErreurs.
 * Chaque appel présente la clé de l'agence dans l'en-tête  Authorization: Bearer <cle>.
 */
@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationsController {

    private final ReservationService service;

    public ReservationsController(ReservationService service) { this.service = service; }

    /** Créer. 201 + Location la première fois ; 200 (sans rien créer) si la même Idempotency-Key revient. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReservationVue> creer(@RequestHeader(value = "Authorization", required = false) String auth,
                                                @RequestHeader("Idempotency-Key") String cle,
                                                @Valid @RequestBody DemandeReservation d) {
        String agence = service.identifier(cleAgence(auth));
        ReservationService.Resultat res = service.reserver(agence, cle, d.offreId(), d.nom(), d.prenom(), d.arrivee(), d.depart());
        Reservation r = res.reservation();
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(r.id()).toUri();
        return ResponseEntity.status(res.creee() ? HttpStatus.CREATED : HttpStatus.OK)
                .location(location)
                .eTag(etag(r))
                .body(ReservationVue.depuis(r, base()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservationVue> une(@RequestHeader(value = "Authorization", required = false) String auth,
                                              @PathVariable String id) {
        Reservation r = service.une(service.identifier(cleAgence(auth)), id);
        return ResponseEntity.ok().eTag(etag(r)).body(ReservationVue.depuis(r, base()));
    }

    /** Remplacer : exige If-Match avec l'ETag lu juste avant (sinon 428), et qu'il soit encore le bon (sinon 412). */
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReservationVue> modifier(@RequestHeader(value = "Authorization", required = false) String auth,
                                                   @RequestHeader(value = "If-Match", required = false) String ifMatch,
                                                   @PathVariable String id,
                                                   @Valid @RequestBody DemandeReservation d) {
        String agence = service.identifier(cleAgence(auth));
        Reservation r = service.modifier(agence, id, version(ifMatch), d.offreId(), d.nom(), d.prenom(), d.arrivee(), d.depart());
        return ResponseEntity.ok().eTag(etag(r)).body(ReservationVue.depuis(r, base()));
    }

    /** Annuler : 204 la première fois, 404 ensuite (elle n'existe plus). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> annuler(@RequestHeader(value = "Authorization", required = false) String auth,
                                        @PathVariable String id) {
        service.annuler(service.identifier(cleAgence(auth)), id);
        return ResponseEntity.noContent().build();
    }

    /** "Bearer soleil2026" -> "soleil2026" (null si l'en-tête est absent ou d'une autre forme). */
    private static String cleAgence(String auth) {
        return (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7).trim() : null;
    }

    /** L'ETag d'une réservation, c'est simplement son numéro de version entre guillemets : "1", "2"... */
    private static String etag(Reservation r) { return "\"" + r.version() + "\""; }

    /** If-Match: "2" -> 2 ; absent -> null ; illisible -> -1 (une version qui n'existe jamais, donc 412). */
    private static Integer version(String ifMatch) {
        if (ifMatch == null) return null;
        try { return Integer.valueOf(ifMatch.replace("\"", "").trim()); }
        catch (NumberFormatException e) { return -1; }
    }

    private String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }
}
