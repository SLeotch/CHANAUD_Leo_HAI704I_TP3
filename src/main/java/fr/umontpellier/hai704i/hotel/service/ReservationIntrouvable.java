package fr.umontpellier.hai704i.hotel.service;

/** La réservation demandée n'existe pas. Traduite en 404 par l'API. */
public class ReservationIntrouvable extends RuntimeException {
    public ReservationIntrouvable(String id) { super("Aucune réservation d'identifiant " + id); }
}
