package fr.umontpellier.hai704i.hotel.depot.memoire;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import fr.umontpellier.hai704i.hotel.depot.ReservationDepot;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** Échafaudage en mémoire (A2 à A7). Depuis l'A8, utilisé seulement avec --spring.profiles.active=memoire */
@Repository
@Profile("memoire")
public class ReservationDepotMemoire implements ReservationDepot {

    private final Map<String, Reservation> reservations = new ConcurrentHashMap<>();

    @Override public void enregistrer(Reservation r) { reservations.put(r.id(), r); }

    @Override public Optional<Reservation> parId(String id) { return Optional.ofNullable(reservations.get(id)); }

    @Override public Optional<Reservation> parCle(String agence, String cle) {
        return reservations.values().stream()
                .filter(r -> r.agence().equals(agence) && r.cle().equals(cle))
                .findFirst();
    }

    @Override public List<Reservation> pourOffre(long offreId) {
        return reservations.values().stream().filter(r -> r.offreId() == offreId).toList();
    }

    @Override public void supprimer(String id) { reservations.remove(id); }
}
