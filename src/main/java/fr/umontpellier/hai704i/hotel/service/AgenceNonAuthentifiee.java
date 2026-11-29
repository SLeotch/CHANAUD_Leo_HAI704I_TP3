package fr.umontpellier.hai704i.hotel.service;

/** Pas de clé, ou une clé qu'aucune agence partenaire ne possède. Traduit en 401 par l'API. */
public class AgenceNonAuthentifiee extends RuntimeException {
    public AgenceNonAuthentifiee() { super("Agence non authentifiée : présentez la clé de votre agence"); }
}
