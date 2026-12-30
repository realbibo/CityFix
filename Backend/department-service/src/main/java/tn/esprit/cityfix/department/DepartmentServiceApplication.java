package tn.esprit.cityfix.department;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Microservice Département & Agent (MySQL)
 * Responsable : Bechir Hammoudi
 */
@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Département", version = "0.0.1",
        description = "Départements municipaux, agents et zones de service."))
public class DepartmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartmentServiceApplication.class, args);
    }
}
