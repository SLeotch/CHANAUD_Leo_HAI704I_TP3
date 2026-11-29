package fr.umontpellier.hai704i.hotel.api;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/** Bonus C : le titre de la description OpenAPI. Le reste (chemins, schémas) est engendré depuis les contrôleurs. */
@Configuration
@OpenAPIDefinition(info = @Info(title = "API de l'hôtel (TP3 HAI704I)", version = "v1",
        description = "Offres, photo et réservations. Les réservations demandent Authorization: Bearer <clé d'agence>."))
public class ConfigOpenApi { }
