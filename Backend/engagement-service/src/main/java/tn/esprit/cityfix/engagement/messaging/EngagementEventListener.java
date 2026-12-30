package tn.esprit.cityfix.engagement.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.engagement.service.FeedbackService;

import java.io.IOException;

/** Consomme InterventionCompleted. Un message illisible part dans la dead-letter queue (cityfix.dlq). */
@Component
@RequiredArgsConstructor
public class EngagementEventListener {

    private final FeedbackService feedbacks;
    private final ObjectMapper json;

    @RabbitListener(queues = "${cityfix.messaging.queue}")
    public void onInterventionCompleted(Message message) {
        Events.InterventionCompleted event;
        try {
            event = json.readValue(message.getBody(), Events.InterventionCompleted.class);
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("InterventionCompleted illisible", e);
        }
        if (event.reportId() == null || event.reportId().isBlank()) {
            throw new AmqpRejectAndDontRequeueException("InterventionCompleted sans reportId");
        }
        feedbacks.openRating(event.reportId(), event.interventionId());
    }
}
