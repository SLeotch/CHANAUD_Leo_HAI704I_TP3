package fr.umontpellier.hai704i.agence.metier;

/** L'identifiant d'offre donné à l'agence ne correspond à aucun de ses hôtels (A7). */
public class OffreInconnue extends RuntimeException {
    public OffreInconnue(String message) { super(message); }
}
