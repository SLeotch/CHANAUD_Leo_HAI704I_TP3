package fr.umontpellier.hai704i.hotel.depot;

import java.util.List;
import java.util.Optional;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** La frontière de persistance des réservations. */
public interface ReservationDepot {
    void enregistrer(Reservation r);
    Optional<Reservation> parId(String id);
    List<Reservation> pourOffre(long offreId);
}
