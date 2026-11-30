package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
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
    @Operation(summary = "Créer une réservation (clé d'agence + Idempotency-Key obligatoires)")
    @ApiResponse(responseCode = "201", description = "Réservation créée",
            headers = { @Header(name = "Location", description = "adresse de la réservation"),
                        @Header(name = "ETag", description = "version de la réservation, ex. \"1\"") })
    @ApiResponse(responseCode = "200", description = "Rejeu de la même Idempotency-Key : la même réservation, rien de créé",
            headers = @Header(name = "Location", description = "adresse de la réservation déjà créée"))
    @ApiResponse(responseCode = "400", description = "JSON illisible, champ manquant ou Idempotency-Key absente", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Clé d'agence absente ou inconnue (avec WWW-Authenticate)",
            headers = @Header(name = "WWW-Authenticate", description = "Bearer realm=\"hotel\""), content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Chambre déjà réservée sur ces dates", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "415", description = "Corps qui n'est pas du JSON", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Offre inexistante, dates inversées ou hors disponibilité", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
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

    /** Annuler : 204 la première fois, 409 ensuite (elle est déjà annulée, bonus E). */
    @Operation(summary = "Annuler une réservation")
    @ApiResponse(responseCode = "204", description = "Annulée (pas de corps)")
    @ApiResponse(responseCode = "401", description = "Clé d'agence absente ou inconnue", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Réservation inconnue", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Réservation déjà annulée", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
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
