package tn.esprit.cityfix.sla.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaPolicy;
import tn.esprit.cityfix.sla.repository.SlaPolicyRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static tn.esprit.cityfix.sla.entity.Priority.CRITICAL;
import static tn.esprit.cityfix.sla.entity.Priority.HIGH;
import static tn.esprit.cityfix.sla.entity.Priority.LOW;
import static tn.esprit.cityfix.sla.entity.Priority.MEDIUM;

/**
 * Crée les 20 politiques SLA (5 catégories x 4 priorités) si la table est vide.
 * Délais en heures : par exemple un nid-de-poule critique (ROADS, CRITICAL) doit être réparé en 4 h.
 */
@Component
@ConditionalOnProperty(name = "cityfix.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SlaPolicySeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SlaPolicySeeder.class);

    /** Catégorie → délais pour CRITICAL, HIGH, MEDIUM, LOW. */
    private static final Map<String, int[]> DELAYS = Map.of(
            "ROADS", new int[]{4, 24, 72, 168},
            "LIGHTING", new int[]{8, 48, 96, 168},
            "WASTE", new int[]{6, 24, 48, 96},
            "WATER", new int[]{2, 12, 48, 96},
            "GREEN", new int[]{24, 72, 168, 336});

    private static final Priority[] ORDER = {CRITICAL, HIGH, MEDIUM, LOW};

    private final SlaPolicyRepository repository;
    private final SlaProperties properties;

    public SlaPolicySeeder(SlaPolicyRepository repository, SlaProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        List<SlaPolicy> policies = new ArrayList<>();
        DELAYS.forEach((category, delays) -> {
            for (int i = 0; i < ORDER.length; i++) {
                policies.add(new SlaPolicy(category, ORDER[i], delays[i], properties.getDefaultWarningThreshold()));
            }
        });
        repository.saveAll(policies);
        log.info("{} politiques SLA créées (délais en {})", policies.size(), properties.getTimeUnit());
    }
}
