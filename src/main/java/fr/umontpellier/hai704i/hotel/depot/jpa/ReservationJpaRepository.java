package fr.umontpellier.hai704i.hotel.depot.jpa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data déduit la requête du nom de la méthode : findByAgenceAndCle -> WHERE agence = ? AND cle = ? */
interface ReservationJpaRepository extends JpaRepository<ReservationEntite, String> {
    Optional<ReservationEntite> findByAgenceAndCle(String agence, String cle);
    List<ReservationEntite> findByOffreId(long offreId);
}
