package fr.umontpellier.hai704i.hotel;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Les agences partenaires, lues dans application.properties :
 *   hotel.agences.<cle secrète>=<nom de l'agence>
 * Rien n'est écrit en dur dans le code : on ajoute une agence sans recompiler.
 */
@ConfigurationProperties("hotel")
public record ConfigAgences(Map<String, String> agences) { }
