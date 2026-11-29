package fr.umontpellier.hai704i.hotel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan   // pour que Spring remplisse ConfigAgences
public class Application {

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

}
