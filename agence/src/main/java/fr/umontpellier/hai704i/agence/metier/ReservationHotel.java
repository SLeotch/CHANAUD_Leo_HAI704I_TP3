package fr.umontpellier.hai704i.agence.metier;

import java.time.LocalDate;

/** Une réservation relue chez l'hôtel (A8 : « retrouver une réservation »). */
public record ReservationHotel(String id, long offreId, String nom, String prenom,
                               LocalDate arrivee, LocalDate depart, double prixTotal) { }
