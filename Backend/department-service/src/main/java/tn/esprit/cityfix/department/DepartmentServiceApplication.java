package tn.esprit.cityfix.department;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Microservice Département & Agent (MySQL).
 * Responsable : Bechir Hammoudi
 */
@SpringBootApplication
@EnableFeignClients
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Département & Agent", version = "0.0.1"))
public class DepartmentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DepartmentServiceApplication.class, args);
    }
}
