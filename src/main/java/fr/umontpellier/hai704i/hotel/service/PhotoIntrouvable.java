package fr.umontpellier.hai704i.hotel.service;

/** Faute métier : l'offre existe mais n'a pas de photo. Traduite en 404 par l'API. */
public class PhotoIntrouvable extends RuntimeException {
    public PhotoIntrouvable(long id) { super("L'offre " + id + " n'a pas de photo"); }
}
