package tn.esprit.cityfix.sla.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * L'heure courante passe par un {@link Clock} injecté : les tests remplacent cette horloge
 * pour « avancer le temps » et vérifier AT_RISK / BREACHED sans attendre des heures.
 */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
