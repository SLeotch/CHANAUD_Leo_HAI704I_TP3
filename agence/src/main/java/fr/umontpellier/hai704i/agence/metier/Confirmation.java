package fr.umontpellier.hai704i.agence.metier;

/** Ce que l'agence retient d'une réservation. rejeu = true si l'hôtel a reconnu la clé et n'a rien créé de plus. */
public record Confirmation(String id, double prixTotal, String adresse, String version, boolean rejeu) { }
