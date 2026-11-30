package fr.umontpellier.hai704i.agence;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree d'une AGENCE (un processus = une agence).
 *
 * Spring Boot demarre le serveur gRPC de l'agence (pour le comparateur).
 * L'agence ouvrira aussi, elle-meme, un canal vers chaque hotel (package clienthotel).
 *
 * Lancer une deuxieme agence, sans recompiler :
 *   java -jar agence/target/agence-1.0.0.jar --spring.grpc.server.port=9192
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
