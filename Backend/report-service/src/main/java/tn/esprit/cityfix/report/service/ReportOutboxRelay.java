package tn.esprit.cityfix.report.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.report.domain.Report;
import tn.esprit.cityfix.report.messaging.ReportEventPublisher;
import tn.esprit.cityfix.report.repository.ReportRepository;

/** Renvoie les ReportCreated restés en attente quand RabbitMQ était indisponible. */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "cityfix.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class ReportOutboxRelay {

    private final ReportRepository repository;
    private final ReportEventPublisher publisher;
    private final ReportService reports;

    @Scheduled(fixedDelayString = "${cityfix.outbox.retry-interval-ms:30000}", initialDelay = 10000)
    public void relay() {
        for (Report r : repository.findTop50ByCreatedEventPublishedFalse()) {
            if (!publisher.publishCreated(r)) {
                return; // RabbitMQ toujours arrêté : inutile d'essayer les suivants
            }
            reports.markPublished(r, true);
            log.info("Outbox : ReportCreated {} renvoyé", r.getId());
        }
    }
}
