package tn.esprit.cityfix.engagement;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Microservice Engagement citoyen (PostgreSQL).
 * Responsable : Ahmed Rajhi
 */
@SpringBootApplication
@EnableFeignClients
@EnableScheduling
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Engagement citoyen", version = "2.0.0",
        description = "Votes, commentaires et notes de satisfaction. Vérifie le signalement en synchrone (OpenFeign), "
                + "publie PriorityBoosted et consomme InterventionCompleted (RabbitMQ)."))
public class EngagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EngagementServiceApplication.class, args);
    }
}
