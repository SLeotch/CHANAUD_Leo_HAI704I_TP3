package fr.umontpellier.hai704i.agence.client;

import java.time.Duration;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import fr.umontpellier.hai704i.agence.ConfigAgence;
import fr.umontpellier.hai704i.agence.metier.FournisseurOffres;

/** Fabrique UN ClientHotel par hôtel listé dans agence.hotels (A6). */
@Configuration
public class ConfigClients {

    @Bean
    List<FournisseurOffres> hotels(RestClient.Builder builder, ConfigAgence config) {
        Duration delai = Duration.ofMillis(config.delaiMs());
        return config.hotels().entrySet().stream()
                .map(h -> (FournisseurOffres) new ClientHotel(builder.clone(), h.getKey(), h.getValue(), delai, config.cle()))
                .toList();
    }
}
