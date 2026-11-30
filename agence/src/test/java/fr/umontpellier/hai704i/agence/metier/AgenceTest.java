package fr.umontpellier.hai704i.agence.metier;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import fr.umontpellier.hai704i.agence.ConfigAgence;

/** A8 : tests du métier de l'agence, sans réseau : les hôtels sont des faux écrits ici. */
class AgenceTest {

    private static final LocalDate ARRIVEE = LocalDate.of(2026, 12, 10), DEPART = LocalDate.of(2026, 12, 12);

    /** Un faux hôtel : soit il rend une offre, soit il lève la panne qu'on lui donne. */
    record FauxHotel(String nom, HotelEnPanne.Cause panne) implements FournisseurOffres {
        public List<OffreHotel> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
            if (panne != null) throw new HotelEnPanne(panne, nom + " en panne");
            return List.of(new OffreHotel(nom, 1, "Hôtel " + nom, "Montpellier", 3, 2, 100.0));
        }
        public Confirmation reserver(long offreId, String n, String p, LocalDate a, LocalDate d, String cle) {
            return new Confirmation("r-1", 200.0, null, "\"1\"", false);
        }
        public ReservationHotel reservation(String id) { return null; }
        public boolean annuler(String adresse) { return false; }
    }

    private static Agence agence(FournisseurOffres... hotels) {
        return new Agence(List.of(hotels), new ConfigAgence("AG-TEST", 0.10, Map.of(), "cle", 1000));
    }

    @Test
    void laMargeEstAppliquee() {
        assertEquals(110.0, agence().prixPublie(100.0));
        assertEquals(97.9, agence().prixPublie(89.0));
    }

    @Test
    void unHotelEnPanneDonneUnResultatPartiel() {
        ResultatRecherche r = agence(new FauxHotel("a", null), new FauxHotel("b", HotelEnPanne.Cause.INJOIGNABLE))
                .chercher("Montpellier", ARRIVEE, DEPART, 2);
        assertEquals(1, r.offres().size());
        assertEquals(1, r.echecs().size());
        assertEquals("b", r.echecs().get(0).hotel());
        assertEquals(200, r.statut());
    }

    @Test
    void siPlusAucunHotelNeRepondCestLaFauteDeLAmont() {
        assertEquals(502, agence(new FauxHotel("a", HotelEnPanne.Cause.ERREUR_SERVEUR),
                new FauxHotel("b", HotelEnPanne.Cause.INJOIGNABLE)).chercher(null, null, null, null).statut());
        assertEquals(504, agence(new FauxHotel("a", HotelEnPanne.Cause.DELAI_DEPASSE),
                new FauxHotel("b", HotelEnPanne.Cause.DELAI_DEPASSE)).chercher(null, null, null, null).statut());
    }

    @Test
    void reserverChezUnHotelInconnuEstRefuse() {
        assertThrows(OffreInconnue.class,
                () -> agence(new FauxHotel("a", null)).reserver("z", 1, "A", "B", ARRIVEE, DEPART, "k"));
    }
}
