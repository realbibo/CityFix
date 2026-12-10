package tn.esprit.cityfix.intervention;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice Intervention. Responsable : Oussema Seghir.
 * Ce squelette contient l'appel synchrone vers Signalement (OpenFeign + Resilience4j).
 * À compléter : entités Intervention / InterventionLog (PostgreSQL), CRUD, événements RabbitMQ.
 */
@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Intervention", version = "0.0.1",
        description = "Planification et suivi des interventions. Appelle Signalement en synchrone (OpenFeign)."))
public class InterventionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InterventionServiceApplication.class, args);
    }
}
