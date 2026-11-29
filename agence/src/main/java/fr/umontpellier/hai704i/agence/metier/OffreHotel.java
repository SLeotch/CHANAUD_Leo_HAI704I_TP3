package fr.umontpellier.hai704i.agence.metier;

/**
 * Une offre telle que l'AGENCE la voit. Ce n'est pas la classe de l'hôtel : juste ce dont l'agence a besoin.
 * source = le nom de l'hôtel dans NOTRE configuration (A6), pour savoir à qui réserver ensuite.
 */
public record OffreHotel(String source, long id, String hotel, String ville, int etoiles, int lits, double prixNuit) { }
