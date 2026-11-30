package fr.umontpellier.hai704i.agence.metier;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.springframework.stereotype.Service;
import fr.umontpellier.hai704i.agence.ConfigAgence;

/** Le métier de l'agence (A6) : interroger TOUS les hôtels et composer leurs réponses. */
@Service
public class Agence {

    private final List<FournisseurOffres> hotels;
    private final double marge;

    public Agence(List<FournisseurOffres> hotels, ConfigAgence config) {
        this.hotels = hotels;
        this.marge = config.marge();
    }

    /** A7 : le prix que l'agence publie, marge comprise, arrondi au centime. Le prix de l'hôtel ne sort pas d'ici. */
    public double prixPublie(double prixHotel) {
        return Math.round(prixHotel * (1 + marge) * 100) / 100.0;
    }

    public ResultatRecherche chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes) {
        // 1) On lance tous les appels EN MÊME TEMPS : un hôtel lent ne fait pas attendre les autres,
        //    et la recherche dure au pire un délai d'attente, pas la somme des délais.
        Map<FournisseurOffres, CompletableFuture<List<OffreHotel>>> appels = new LinkedHashMap<>();
        for (FournisseurOffres h : hotels)
            appels.put(h, CompletableFuture.supplyAsync(() -> h.chercher(ville, arrivee, depart, personnes)));

        // 2) On récupère chaque réponse : les offres d'un côté, les échecs nommés de l'autre.
        List<OffreHotel> offres = new ArrayList<>();
        List<ResultatRecherche.Echec> echecs = new ArrayList<>();
        appels.forEach((h, appel) -> {
            try {
                offres.addAll(appel.join());
            } catch (CompletionException e) {
                if (e.getCause() instanceof HotelEnPanne p)
                    echecs.add(new ResultatRecherche.Echec(h.nom(), p.incident(), p.getMessage()));
                else
                    echecs.add(new ResultatRecherche.Echec(h.nom(), null, e.getCause().getMessage()));
            }
        });
        offres.sort(Comparator.comparingDouble(OffreHotel::prixNuit));   // les moins chères d'abord
        return new ResultatRecherche(offres, echecs, hotels.size());
    }

    /** On réserve chez l'hôtel d'où vient l'offre (son nom dans la configuration). */
    public Confirmation reserver(String hotel, long offreId, String nom, String prenom,
                                 LocalDate arrivee, LocalDate depart, String cle) {
        return hotel(hotel).reserver(offreId, nom, prenom, arrivee, depart, cle);
    }

    /** A8 : relire une réservation chez l'hôtel qui la porte. */
    public ReservationHotel reservation(String hotel, String id) {
        return hotel(hotel).reservation(id);
    }

    /** Bonus E : l'agence ne connaît que l'adresse renvoyée par l'hôtel, le reste vient des liens. */
    public boolean annuler(String hotel, String adresse) {
        return hotel(hotel).annuler(adresse);
    }

    private FournisseurOffres hotel(String nom) {
        return hotels.stream().filter(x -> x.nom().equals(nom)).findFirst()
                .orElseThrow(() -> new OffreInconnue("hôtel inconnu : " + nom));
    }
}
