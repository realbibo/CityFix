package tn.esprit.cityfix.report;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice Signalement (MongoDB)
 * Responsable : Youssef Laaradh
 */
@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Signalement", version = "0.0.1",
        description = "Signalements citoyens : photos, position GPS et cycle de vie (SUBMITTED → RESOLVED)."))
public class ReportServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReportServiceApplication.class, args);
    }
}
