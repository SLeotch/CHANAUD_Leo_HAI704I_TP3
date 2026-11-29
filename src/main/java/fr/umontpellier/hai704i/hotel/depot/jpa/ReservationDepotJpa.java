package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** A8 : la 2e réalisation de ReservationDepot, en base H2. Traduit Reservation <-> ReservationEntite. */
@Repository
@Profile("!memoire & !mysql")
public class ReservationDepotJpa implements ReservationDepot {

    private final ReservationJpaRepository repo;

    public ReservationDepotJpa(ReservationJpaRepository repo) { this.repo = repo; }

    @Override public void enregistrer(Reservation r) { repo.save(new ReservationEntite(r)); }

    @Override public Optional<Reservation> parId(String id) { return repo.findById(id).map(ReservationEntite::versDomaine); }

    @Override public Optional<Reservation> parCle(String agence, String cle) {
        return repo.findByAgenceAndCle(agence, cle).map(ReservationEntite::versDomaine);
    }

    @Override public List<Reservation> pourOffre(long offreId) {
        return repo.findByOffreId(offreId).stream().map(ReservationEntite::versDomaine).toList();
    }

    @Override public void supprimer(String id) { repo.deleteById(id); }
}
