package fr.umontpellier.hai704i.hotel.service;

/** Les critères de recherche (la query string) sont incohérents. Traduit en 400 par l'API. */
public class CriteresInvalides extends RuntimeException {
    public CriteresInvalides(String message) { super(message); }
}
