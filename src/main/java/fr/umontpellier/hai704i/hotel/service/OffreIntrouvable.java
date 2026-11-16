package fr.umontpellier.hai704i.hotel.service;

/** Faute métier : l'offre demandée n'existe pas. Traduite en 404 par l'API. */
public class OffreIntrouvable extends RuntimeException {
    public OffreIntrouvable(long id) { super("Aucune offre d'identifiant " + id); }
}