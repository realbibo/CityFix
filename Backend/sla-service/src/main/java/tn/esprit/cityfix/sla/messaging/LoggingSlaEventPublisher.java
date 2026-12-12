package tn.esprit.cityfix.sla.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Utilisé quand RabbitMQ est désactivé (EVENTS_ENABLED=false) : l'événement est seulement journalisé. */
@Component
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingSlaEventPublisher implements SlaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingSlaEventPublisher.class);

    @Override
    public void slaBreached(Events.SlaBreached event) {
        log.info("[messaging désactivé] {} non publié : {}", Events.SLA_BREACHED, event);
    }
}
