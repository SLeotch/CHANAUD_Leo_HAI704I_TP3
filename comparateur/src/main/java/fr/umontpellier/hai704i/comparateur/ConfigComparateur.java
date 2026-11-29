package fr.umontpellier.hai704i.comparateur;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** agences : nom -> adresse de son API. Même principe que la liste d'hôtels de l'agence (A6). */
@ConfigurationProperties("comparateur")
public record ConfigComparateur(Map<String, String> agences, long delaiMs) { }
