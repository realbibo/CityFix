package tn.esprit.cityfix.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway : point d'entrée unique (port 8080) devant tous les microservices.
 * Les routes sont dans application.yml. Responsable : Oussema Seghir.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
