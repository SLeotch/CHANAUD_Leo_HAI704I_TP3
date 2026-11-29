package fr.umontpellier.hai704i.agence.client;

import java.time.LocalDate;

/** Ce que l'agence ENVOIE à POST /api/v1/reservations (même forme que DemandeReservation de l'hôtel). */
record DemandeJson(long offreId, String nom, String prenom, LocalDate arrivee, LocalDate depart) { }

/** Ce que l'hôtel RENVOIE : on ne garde que les champs utiles, Jackson ignore les autres. */
record ReservationJson(String id, long offreId, Client client, LocalDate arrivee, LocalDate depart, double prixTotal) {
    record Client(String nom, String prenom) { }
}
