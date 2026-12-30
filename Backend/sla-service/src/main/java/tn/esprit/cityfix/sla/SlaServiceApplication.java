package tn.esprit.cityfix.sla;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Microservice SLA &amp; Escalade : fixe un délai par catégorie et priorité, surveille chaque
 * signalement et escalade les retards. Responsable : Rayen Sabri. Port 8086, base MySQL.
 */
@SpringBootApplication
@EnableScheduling
@EnableFeignClients
public class SlaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SlaServiceApplication.class, args);
    }
}
