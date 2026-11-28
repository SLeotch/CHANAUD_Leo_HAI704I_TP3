package fr.umontpellier.hai704i.hotel.api;

import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import jakarta.validation.Valid;
import fr.umontpellier.hai704i.hotel.api.vue.DemandeReservation;
import fr.umontpellier.hai704i.hotel.api.vue.ReservationVue;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;
import fr.umontpellier.hai704i.hotel.service.ReservationService;

/** Traduit HTTP <-> appels du service. Aucune règle métier, aucun try/catch : les fautes vont à GestionErreurs. */
@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationsController {

    private final ReservationService service;

    public ReservationsController(ReservationService service) { this.service = service; }

    /** consumes = JSON : un corps d'un autre type -> 415. @Valid : un contenu invalide -> 422. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ReservationVue> creer(@Valid @RequestBody DemandeReservation d) {
        Reservation r = service.reserver(d.offreId(), d.nom(), d.prenom(), d.arrivee(), d.depart());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(r.id()).toUri();
        return ResponseEntity.created(location).body(ReservationVue.depuis(r, base()));   // 201 + Location
    }

    @GetMapping("/{id}")
    public ReservationVue une(@PathVariable String id) {
        return ReservationVue.depuis(service.une(id), base());
    }

    private String base() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
    }
}
