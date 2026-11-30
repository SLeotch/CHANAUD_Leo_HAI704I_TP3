package fr.umontpellier.hai704i.hotel.service;

/** Bonus E : on ne modifie ni n'annule une réservation déjà annulée. Traduit en 409 par l'API. */
public class ReservationDejaAnnulee extends RuntimeException {
    public ReservationDejaAnnulee(String id) { super("La réservation " + id + " est déjà annulée"); }
}
