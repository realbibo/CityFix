package tn.esprit.cityfix.report.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.report.exception.ReportNotFoundException;
import tn.esprit.cityfix.report.service.ReportService;

import java.io.IOException;

/**
 * Une seule file (report-service.events), plusieurs types d'événements : on aiguille sur la routing key.
 * Un message illisible part directement dans la dead-letter queue ; un signalement inconnu est ignoré.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportEventListener {

    private final ReportService reports;
    private final ObjectMapper json;

    @RabbitListener(queues = "${cityfix.messaging.queue}")
    public void onEvent(Message message) {
        String key = message.getMessageProperties().getReceivedRoutingKey();
        byte[] body = message.getBody();
        try {
            switch (key) {
                case Events.REPORT_CLASSIFIED -> reports.applyClassification(read(body, Events.ReportClassified.class));
                case Events.INTERVENTION_STATUS_CHANGED ->
                        reports.applyInterventionStatus(read(body, Events.InterventionStatusChanged.class));
                case Events.PRIORITY_BOOSTED -> reports.applyPriorityBoost(read(body, Events.PriorityBoosted.class));
                case Events.SLA_BREACHED -> reports.applySlaBreach(read(body, Events.SlaBreached.class));
                default -> log.debug("Routing key ignorée : {}", key);
            }
        } catch (ReportNotFoundException e) {
            log.warn("{} ignoré : {}", key, e.getMessage());
        }
    }

    private <T> T read(byte[] body, Class<T> type) {
        try {
            return json.readValue(body, type);
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("Message illisible pour " + type.getSimpleName(), e);
        }
    }
}
