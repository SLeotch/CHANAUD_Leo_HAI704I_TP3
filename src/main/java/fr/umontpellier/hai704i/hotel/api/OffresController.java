package fr.umontpellier.hai704i.hotel.api;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;
import fr.umontpellier.hai704i.hotel.api.vue.OffreVue;
import fr.umontpellier.hai704i.hotel.api.vue.PageVue;
import fr.umontpellier.hai704i.hotel.service.OffreService;

/** Traduit HTTP <-> appels du service. Aucune règle métier ici, et plus aucune gestion d'erreur (voir GestionErreurs). */
@RestController
@RequestMapping("/api/v1/offres")
public class OffresController {

    private final OffreService service;

    public OffresController(OffreService service) { this.service = service; }

    /** GET /api/v1/offres?ville=&arrivee=&depart=&personnes= : une LECTURE de collection. */
    @GetMapping
    public PageVue<OffreVue> chercher(
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate arrivee,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate depart,
            @RequestParam(required = false) Integer personnes) {
        String base = base();
        List<OffreVue> vues = service.chercher(ville, arrivee, depart, personnes).stream()
                .map(o -> OffreVue.depuis(o, base)).toList();
        String self = ServletUriComponentsBuilder.fromCurrentRequest().toUriString();
        return new PageVue<>(vues, vues.size(), Map.of("self", self));
    }

    /** GET /api/v1/offres/{id} : 200, ou 404 si inconnue. */
    @Operation(summary = "Consulter une offre")
    @ApiResponse(responseCode = "200", description = "L'offre")
    @ApiResponse(responseCode = "404", description = "Offre inconnue",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "Identifiant mal formé (pas un nombre)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public OffreVue une(@PathVariable long id) {
        return OffreVue.depuis(service.une(id), base());
    }

    /**
     * GET /api/v1/offres/{id}/photo : la photo est une sous-ressource, avec sa propre représentation (image/jpeg).
     * produces = image/jpeg : si le client demande Accept: application/json, Spring répond 406 tout seul.
     * ETag = empreinte SHA-256 des octets : même image -> même ETag. Avec If-None-Match identique -> 304 sans corps.
     */
    @GetMapping(value = "/{id}/photo", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> photo(@PathVariable long id,
                                        @RequestHeader(value = "If-None-Match", required = false) String siDifferent) {
        byte[] octets = service.photo(id);
        String etag = "\"" + empreinte(octets) + "\"";
        // Bonus D : une photo de chambre ne change presque jamais -> le client peut la garder 1 jour sans redemander.
        // Après ce délai il revalide avec If-None-Match, et reçoit un 304 sans corps si elle n'a pas changé.
        CacheControl cache = CacheControl.maxAge(Duration.ofDays(1)).cachePublic();
        if (etag.equals(siDifferent)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).eTag(etag).cacheControl(cache).build();
        }
        return ResponseEntity.ok()
                .cacheControl(cache)
                .contentType(MediaType.IMAGE_JPEG)
                .contentLength(octets.length)
                .eTag(etag)
                .body(octets);
    }

    private String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }

    private static String empreinte(byte[] octets) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
