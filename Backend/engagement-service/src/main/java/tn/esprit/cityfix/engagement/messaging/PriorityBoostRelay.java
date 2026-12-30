package tn.esprit.cityfix.engagement.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.engagement.entity.PriorityBoost;
import tn.esprit.cityfix.engagement.repository.PriorityBoostRepository;

/**
 * Envoie à RabbitMQ les PriorityBoosted en attente dans l'outbox.
 * Un vote reste donc accepté quand RabbitMQ est arrêté : l'événement part à son redémarrage.
 */
@Slf4j
@Component
public class PriorityBoostRelay {

    private final PriorityBoostRepository boosts;
    private final RabbitTemplate rabbit;
    private final String exchange;

    public PriorityBoostRelay(PriorityBoostRepository boosts, RabbitTemplate rabbit,
                              @Value("${cityfix.messaging.exchange}") String exchange) {
        this.boosts = boosts;
        this.rabbit = rabbit;
        this.exchange = exchange;
    }

    @Scheduled(fixedDelayString = "${cityfix.outbox.interval-ms:3000}")
    public void publishPending() {
        for (PriorityBoost boost : boosts.findByPublishedFalse()) {
            try {
                rabbit.convertAndSend(exchange, Events.PRIORITY_BOOSTED,
                        new Events.PriorityBoosted(boost.getReportId(), boost.getVotes()));
            } catch (AmqpException e) {
                log.warn("RabbitMQ indisponible, PriorityBoosted {} gardé dans l'outbox : {}",
                        boost.getReportId(), e.getMessage());
                return;
            }
            boost.markPublished();
            boosts.save(boost);
            log.info("PriorityBoosted publié pour {} ({} votes)", boost.getReportId(), boost.getVotes());
        }
    }
}
