package fr.umontpellier.hai704i.agence;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tout ce qui commence par "agence." dans application.properties.
 * hotels : nom de l'hôtel -> son adresse (A6). Ajouter une ligne = un hôtel de plus, sans recompiler.
 * nom, marge : qui est l'agence et combien elle prend (A7). marge = 0.10 veut dire +10 %.
 */
@ConfigurationProperties("agence")
public record ConfigAgence(String nom, double marge, Map<String, String> hotels, String cle, long delaiMs) { }
