package fr.umontpellier.hai704i.agence.metier;

import java.time.LocalDate;
import java.util.List;

/**
 * Ce que le métier attend d'un hôtel, sans savoir que c'est du HTTP derrière.
 * Peut lever HotelRefuse (l'hôtel a répondu non) ou HotelEnPanne (pas de réponse exploitable).
 */
public interface FournisseurOffres {
    List<OffreHotel> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes);
}
