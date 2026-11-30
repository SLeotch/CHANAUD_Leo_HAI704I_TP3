package fr.umontpellier.hai704i.hotel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree d'un HOTEL (un processus = un hotel).
 *
 * Spring Boot demarre le serveur gRPC sur le port de application.properties,
 * et y enregistre automatiquement chaque service gRPC (classe annotee @Service
 * qui herite d'une classe engendree par protoc).
 *
 * Lancer un deuxieme hotel, sans recompiler :
 *   java -jar hotel/target/hotel-1.0.0.jar --spring.grpc.server.port=9092
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
