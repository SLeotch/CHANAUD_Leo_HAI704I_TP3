package fr.umontpellier.hai704i.agence.metier;

import java.util.List;

/**
 * Le résultat PARTIEL d'une recherche sur plusieurs hôtels (A6) :
 * les offres obtenues, ET la liste nommée de ce qui a échoué. On ne cache rien, on ne jette rien.
 */
public record ResultatRecherche(List<OffreHotel> offres, List<Echec> echecs, int interroges) {

    /** Un hôtel qui n'a pas donné d'offres, et pourquoi. panne = null si c'est un refus (4xx). */
    public record Echec(String hotel, HotelEnPanne.Cause panne, String raison) { }

    /** Le code HTTP que l'agence rendra (en A7, quand elle aura sa propre API). */
    public int statut() {
        if (echecs.size() < interroges) return 200;   // au moins un hôtel a répondu : résultat utile
        if (echecs.stream().anyMatch(e -> e.panne() == null)) return 400;   // les hôtels refusent NOTRE demande
        if (echecs.stream().allMatch(e -> e.panne() == HotelEnPanne.Cause.DELAI_DEPASSE)) return 504;
        return 502;   // rien à rendre, et c'est la faute de l'amont (les hôtels), pas de l'agence
    }
}
