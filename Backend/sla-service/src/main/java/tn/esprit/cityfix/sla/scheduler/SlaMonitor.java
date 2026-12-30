package tn.esprit.cityfix.sla.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.sla.dto.TrackerDtos.CheckReport;
import tn.esprit.cityfix.sla.service.SlaTrackerService;

/**
 * Contrôle planifié des échéances (toutes les 5 minutes ; 15 s avec le profil demo).
 * Le dépassement d'un délai n'est déclenché par aucun autre service : il faut vérifier
 * périodiquement. Avec plusieurs instances du service, un verrou (ex. ShedLock) éviterait
 * un double contrôle ; ici une seule instance porte le contrôle.
 */
@Component
@ConditionalOnProperty(name = "cityfix.sla.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class SlaMonitor {

    private static final Logger log = LoggerFactory.getLogger(SlaMonitor.class);

    private final SlaTrackerService trackerService;

    public SlaMonitor(SlaTrackerService trackerService) {
        this.trackerService = trackerService;
    }

    @Scheduled(initialDelayString = "${cityfix.sla.scheduler.initial-delay-ms:30000}",
            fixedDelayString = "${cityfix.sla.scheduler.interval-ms:300000}")
    public void checkDeadlines() {
        try {
            CheckReport report = trackerService.checkDeadlines();
            if (report.atRisk() + report.breached() + report.retried() + report.escalatedToAdmin() > 0) {
                log.info("Contrôle SLA : {}", report);
            }
        } catch (RuntimeException e) {
            // Une erreur ne doit pas arrêter les contrôles suivants.
            log.error("Contrôle SLA en échec : {}", e.getMessage(), e);
        }
    }
}
