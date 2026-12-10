package tn.esprit.cityfix.report.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Dates createdAt / updatedAt automatiques et tâche planifiée de l'outbox.
 * Classe séparée pour que les tests @WebMvcTest ne chargent pas MongoDB.
 */
@Configuration
@EnableMongoAuditing
@EnableScheduling
public class PersistenceConfig {
}
