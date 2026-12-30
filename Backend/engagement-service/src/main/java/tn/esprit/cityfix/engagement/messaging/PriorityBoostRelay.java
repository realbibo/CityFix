package tn.esprit.cityfix.engagement.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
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
    private final ObjectMapper json;
    private final String exchange;

    public PriorityBoostRelay(PriorityBoostRepository boosts, RabbitTemplate rabbit, ObjectMapper json,
                              @Value("${cityfix.messaging.exchange}") String exchange) {
        this.boosts = boosts;
        this.rabbit = rabbit;
        this.json = json;
        this.exchange = exchange;
    }

    @Scheduled(fixedDelayString = "${cityfix.outbox.interval-ms:3000}")
    public void publishPending() {
        for (PriorityBoost boost : boosts.findByPublishedFalse()) {
            try {
                rabbit.send(exchange, Events.PRIORITY_BOOSTED, toMessage(boost));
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

    /** JSON simple, sans nom de classe Java : lisible par n'importe quel service. Persistant par défaut. */
    private Message toMessage(PriorityBoost boost) {
        try {
            return MessageBuilder
                    .withBody(json.writeValueAsBytes(new Events.PriorityBoosted(boost.getReportId(), boost.getVotes())))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .build();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
