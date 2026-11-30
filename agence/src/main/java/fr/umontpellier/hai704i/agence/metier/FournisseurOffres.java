package fr.umontpellier.hai704i.agence.metier;

import java.time.LocalDate;
import java.util.List;

/**
 * Ce que le métier attend d'un hôtel, sans savoir que c'est du HTTP derrière.
 * Peut lever HotelRefuse (l'hôtel a répondu non) ou HotelEnPanne (pas de réponse exploitable).
 */
public interface FournisseurOffres {
    /** Le nom de l'hôtel dans la configuration de l'agence (A6). */
    String nom();

    List<OffreHotel> chercher(String ville, LocalDate arrivee, LocalDate depart, Integer personnes);

    /** cleIdempotence : la même clé renvoyée = la même réservation, jamais une deuxième. */
    Confirmation reserver(long offreId, String nom, String prenom, LocalDate arrivee, LocalDate depart,
                          String cleIdempotence);

    /** A8 : relire une réservation déjà faite chez cet hôtel. */
    ReservationHotel reservation(String id);

    /** Bonus E : annuler la réservation qui est à cette adresse, en suivant ses liens. false si l'hôtel ne le propose plus. */
    boolean annuler(String adresse);
}
