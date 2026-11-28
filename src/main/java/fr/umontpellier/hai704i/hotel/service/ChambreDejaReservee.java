package fr.umontpellier.hai704i.hotel.service;

/** L'offre existe, mais son état (déjà réservée sur ces dates) interdit l'action. Traduit en 409 par l'API. */
public class ChambreDejaReservee extends RuntimeException {
    public ChambreDejaReservee(String message) { super(message); }
}
