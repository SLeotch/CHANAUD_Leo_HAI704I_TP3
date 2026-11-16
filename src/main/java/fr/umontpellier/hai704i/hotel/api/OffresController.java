package fr.umontpellier.hai704i.hotel.api;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import fr.umontpellier.hai704i.hotel.api.vue.OffreVue;
import fr.umontpellier.hai704i.hotel.api.vue.PageVue;
import fr.umontpellier.hai704i.hotel.service.OffreIntrouvable;
import fr.umontpellier.hai704i.hotel.service.OffreService;

/** Traduit HTTP <-> appels du service. Aucune règle métier ici. */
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
    @GetMapping("/{id}")
    public OffreVue une(@PathVariable long id) {
        return OffreVue.depuis(service.une(id), base());
    }

    /** Provisoire : en A3, ce traitement part dans un @RestControllerAdvice. */
    @ExceptionHandler(OffreIntrouvable.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail introuvable(OffreIntrouvable e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    private String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }
}
