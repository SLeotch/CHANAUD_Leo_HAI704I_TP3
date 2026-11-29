package fr.umontpellier.hai704i.comparateur;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * A7 : le comparateur, 3e niveau. Un projet À PART : il ne connaît ni les classes de l'agence, ni celles de l'hôtel,
 * seulement l'API REST des agences.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ComparateurApplication {
    public static void main(String[] args) {
        SpringApplication.run(ComparateurApplication.class, args);
    }
}
