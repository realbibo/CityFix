package tn.esprit.cityfix.sla.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.sla.service.SlaTrackerService;

import java.io.IOException;

/**
 * Une seule file (sla-service.events) reçoit trois types d'événements : la clé de routage
 * dit lequel. Un message illisible part directement dans la dead-letter queue.
 */
@Component
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class SlaEventListener {

    private static final Logger log = LoggerFactory.getLogger(SlaEventListener.class);

    private final SlaTrackerService trackerService;
    private final ObjectMapper objectMapper;

    public SlaEventListener(SlaTrackerService trackerService, ObjectMapper objectMapper) {
        this.trackerService = trackerService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "${cityfix.messaging.queue}")
    public void onMessage(Message message) {
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        switch (routingKey) {
            case Events.REPORT_CLASSIFIED -> {
                Events.ReportClassified e = read(message, Events.ReportClassified.class);
                trackerService.onReportClassified(e.reportId(), e.category(), e.priority(), e.departmentCode());
            }
            case Events.INTERVENTION_STATUS_CHANGED -> {
                Events.InterventionStatusChanged e = read(message, Events.InterventionStatusChanged.class);
                trackerService.onInterventionStatusChanged(e.reportId(), e.status());
            }
            case Events.INTERVENTION_COMPLETED -> {
                Events.InterventionCompleted e = read(message, Events.InterventionCompleted.class);
                trackerService.onInterventionCompleted(e.reportId(), e.completedAt());
            }
            default -> log.debug("Événement {} ignoré", routingKey);
        }
    }

    private <T> T read(Message message, Class<T> type) {
        try {
            return objectMapper.readValue(message.getBody(), type);
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("Message illisible pour " + type.getSimpleName(), e);
        }
    }
}
