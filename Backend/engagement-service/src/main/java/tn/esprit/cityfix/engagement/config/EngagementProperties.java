package tn.esprit.cityfix.engagement.config;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * Réglages servis par le Config Server (config/engagement-service.yml).
 * Classe avec setters (et non record) : POST /actuator/refresh recharge les valeurs sans redémarrer.
 */
@Getter
@Setter
@Component
@Validated
@ConfigurationProperties("cityfix.engagement")
public class EngagementProperties {

    /** Nombre de votes à partir duquel la priorité du signalement est relevée. */
    @Min(1)
    private int priorityThreshold = 10;

    private String welcomeMessage = "Bienvenue sur Engagement citoyen (configuration locale)";
}
