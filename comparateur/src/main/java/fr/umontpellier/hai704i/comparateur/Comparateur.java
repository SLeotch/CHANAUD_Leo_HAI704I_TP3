package fr.umontpellier.hai704i.comparateur;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/** Le métier du comparateur : interroger toutes les agences, agréger, classer. Ne fait aucun affichage. */
@Service
public class Comparateur {

    private final List<ClientAgence> agences;

    public Comparateur(RestClient.Builder builder, ConfigComparateur config) {
        Duration delai = Duration.ofMillis(config.delaiMs());
        this.agences = config.agences().entrySet().stream()
                .map(a -> new ClientAgence(builder.clone(), a.getKey(), a.getValue(), delai))
                .toList();
    }

    /** Une offre vue par le comparateur : l'offre de l'agence + le nom de l'agence qui la vend. */
    record Ligne(String agence, OffreJson offre) { }

    /** Le résultat d'une recherche : les offres classées, et ce qui n'a pas répondu. */
    record Recherche(List<Ligne> lignes, List<String> problemes) { }

    public Recherche chercher(String ville, LocalDate arrivee, LocalDate depart, int personnes) {
        // 1) toutes les agences en même temps, exactement comme l'agence avec ses hôtels (A6)
        Map<ClientAgence, CompletableFuture<RechercheJson>> appels = new LinkedHashMap<>();
        for (ClientAgence ag : agences)
            appels.put(ag, CompletableFuture.supplyAsync(() -> ag.chercher(ville, arrivee, depart, personnes)));

        // 2) on agrège : les offres de toutes les agences d'un côté, ce qui a échoué de l'autre
        List<Ligne> lignes = new ArrayList<>();
        List<String> problemes = new ArrayList<>();
        appels.forEach((ag, appel) -> {
            try {
                RechercheJson r = appel.join();
                r.offres().forEach(o -> lignes.add(new Ligne(ag.nom(), o)));
                // les hôtels en panne vus PAR l'agence : on les signale aussi
                r.echecs().forEach(e -> problemes.add(ag.nom() + " / " + e.hotel() + " : " + e.raison()));
            } catch (CompletionException e) {
                problemes.add(ag.nom() + " : " + e.getCause().getMessage());
            }
        });

        // 3) classées : la moins chère d'abord
        lignes.sort(Comparator.comparingDouble(l -> l.offre().prixNuit()));
        return new Recherche(lignes, problemes);
    }

    public ClientAgence.Reservation reserver(String agence, String offre, String nom, String prenom,
                                             LocalDate arrivee, LocalDate depart, String cle) {
        return agence(agence).reserver(new DemandeJson(offre, nom, prenom, arrivee, depart), cle);
    }

    public ReservationJson reservation(String agence, String id) {
        return agence(agence).reservation(id);
    }

    public List<String> nomsAgences() {
        return agences.stream().map(ClientAgence::nom).toList();
    }

    private ClientAgence agence(String nom) {
        return agences.stream().filter(a -> a.nom().equals(nom)).findFirst()
                .orElseThrow(() -> new AgenceEnEchec("agence inconnue : " + nom));
    }
}
