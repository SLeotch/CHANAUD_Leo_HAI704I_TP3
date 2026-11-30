package fr.umontpellier.hai704i.hotel.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import fr.umontpellier.hai704i.hotel.ConfigAgences;
import fr.umontpellier.hai704i.hotel.depot.memoire.OffreDepotMemoire;
import fr.umontpellier.hai704i.hotel.depot.memoire.ReservationDepotMemoire;
import fr.umontpellier.hai704i.hotel.domaine.Reservation;

/** A8 : tests du métier, sans réseau ni base (on lui donne les dépôts en mémoire, sans Spring). */
class ReservationServiceTest {

    private static final LocalDate ARRIVEE = LocalDate.of(2027, 1, 10), DEPART = LocalDate.of(2027, 1, 12);
    private ReservationService service;

    @BeforeEach
    void preparer() {
        service = new ReservationService(new OffreDepotMemoire("Hôtel test"), new ReservationDepotMemoire(),
                new ConfigAgences(Map.of("cle-soleil", "AG-SOLEIL")));
    }

    @Test
    void uneCleInconnueEstRefusee() {
        assertThrows(AgenceNonAuthentifiee.class, () -> service.identifier("fausse"));
        assertEquals("AG-SOLEIL", service.identifier("cle-soleil"));
    }

    @Test
    void leRejeuDUneMemeCleRendLaMemeReservation() {
        var premier = service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART);
        var rejeu = service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART);
        assertTrue(premier.creee());
        assertFalse(rejeu.creee());
        assertEquals(premier.reservation().id(), rejeu.reservation().id());
        assertEquals(178.0, premier.reservation().prixTotal());   // 2 nuits à 89 €
    }

    @Test
    void uneChambreDejaPriseEstRefusee() {
        service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART);
        assertThrows(ChambreDejaReservee.class,
                () -> service.reserver("AG-SOLEIL", "k2", 1, "Autre", "Client", ARRIVEE.plusDays(1), DEPART.plusDays(1)));
    }

    @Test
    void uneOffreInexistanteOuDesDatesInverseesSontInvalides() {
        assertThrows(DemandeInvalide.class, () -> service.reserver("AG-SOLEIL", "k1", 99, "A", "B", ARRIVEE, DEPART));
        assertThrows(DemandeInvalide.class, () -> service.reserver("AG-SOLEIL", "k2", 1, "A", "B", DEPART, ARRIVEE));
    }

    @Test
    void uneModificationSurUneVersionPerimeeEstRefusee() {
        Reservation r = service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART).reservation();
        assertThrows(VersionManquante.class,
                () -> service.modifier("AG-SOLEIL", r.id(), null, 1, "Chanaud", "Leo", ARRIVEE, DEPART));

        Reservation v2 = service.modifier("AG-SOLEIL", r.id(), 1, 1, "Chanaud", "Leo", ARRIVEE, DEPART.plusDays(1));
        assertEquals(2, v2.version());
        assertThrows(VersionPerimee.class,
                () -> service.modifier("AG-SOLEIL", r.id(), 1, 1, "Chanaud", "Leo", ARRIVEE, DEPART));
    }

    @Test
    void uneAgenceNeVoitPasLesReservationsDUneAutre() {
        Reservation r = service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART).reservation();
        assertThrows(ReservationIntrouvable.class, () -> service.une("AG-EVASION", r.id()));
    }

    @Test
    void uneReservationAnnuleeResteVisibleEtLibereLaChambre() {
        Reservation r = service.reserver("AG-SOLEIL", "k1", 1, "Chanaud", "Leo", ARRIVEE, DEPART).reservation();
        service.annuler("AG-SOLEIL", r.id());
        assertTrue(service.une("AG-SOLEIL", r.id()).annulee());
        assertThrows(ReservationDejaAnnulee.class, () -> service.annuler("AG-SOLEIL", r.id()));
        // la chambre est de nouveau libre aux mêmes dates
        service.reserver("AG-SOLEIL", "k2", 1, "Autre", "Client", ARRIVEE, DEPART);
    }
}
