package tn.esprit.cityfix.engagement;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice Engagement citoyen (PostgreSQL).
 * Responsable : Ahmed Rajhi
 */
@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Engagement citoyen", version = "0.0.1"))
public class EngagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EngagementServiceApplication.class, args);
    }
}
