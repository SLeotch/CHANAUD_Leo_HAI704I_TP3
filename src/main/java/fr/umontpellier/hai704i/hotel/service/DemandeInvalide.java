package fr.umontpellier.hai704i.hotel.service;

/** Le JSON reçu est bien formé, mais son contenu est inacceptable. Traduit en 422 par l'API. */
public class DemandeInvalide extends RuntimeException {
    public DemandeInvalide(String message) { super(message); }
}
