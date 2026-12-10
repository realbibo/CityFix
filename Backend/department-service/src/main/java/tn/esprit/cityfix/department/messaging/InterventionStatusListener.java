package tn.esprit.cityfix.department.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.department.service.AgentService;

/** Met à jour la charge des agents à chaque InterventionStatusChanged. */
@Component
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class InterventionStatusListener {

    private final AgentService agentService;

    public InterventionStatusListener(AgentService agentService) {
        this.agentService = agentService;
    }

    @RabbitListener(queues = "${cityfix.messaging.intervention-status-queue}")
    public void onInterventionStatusChanged(InterventionStatusChangedEvent event) {
        agentService.applyInterventionStatus(event);
    }
}
