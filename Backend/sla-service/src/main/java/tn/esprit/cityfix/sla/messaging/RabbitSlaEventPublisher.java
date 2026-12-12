package tn.esprit.cityfix.sla.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publie sur l'exchange cityfix.events. L'envoi a lieu APRÈS le commit de la transaction :
 * si l'enregistrement du retard échoue, aucun événement « fantôme » n'est annoncé.
 */
@Component
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class RabbitSlaEventPublisher implements SlaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitSlaEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;

    public RabbitSlaEventPublisher(RabbitTemplate rabbitTemplate,
                                   @Value("${cityfix.messaging.exchange}") String exchange) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
    }

    @Override
    public void slaBreached(Events.SlaBreached event) {
        afterCommit(() -> {
            rabbitTemplate.convertAndSend(exchange, Events.SLA_BREACHED, event);
            log.info("Publié {} : {}", Events.SLA_BREACHED, event);
        });
    }

    private static void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
