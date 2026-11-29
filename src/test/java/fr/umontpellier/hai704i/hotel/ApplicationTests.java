package fr.umontpellier.hai704i.hotel;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:test")   // base en mémoire pour le test
class ApplicationTests {

	@Test
	void contextLoads() {
	}

}
