package tn.esprit.cityfix.report.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import tn.esprit.cityfix.report.exception.ReportNotFoundException;
import tn.esprit.cityfix.report.service.ReportService;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReportEventListenerTest {

    ReportService service = mock(ReportService.class);
    ObjectMapper json = Jackson2ObjectMapperBuilder.json().build(); // comme Spring Boot : champs inconnus ignorés
    ReportEventListener listener = new ReportEventListener(service, json);

    private static Message message(String routingKey, String body) {
        MessageProperties props = new MessageProperties();
        props.setReceivedRoutingKey(routingKey);
        return new Message(body.getBytes(StandardCharsets.UTF_8), props);
    }

    @Test
    void dispatchesOnRoutingKey() {
        listener.onEvent(message("report.classified",
                "{\"reportId\":\"r1\",\"category\":\"ROADS\",\"priority\":\"HIGH\",\"departmentCode\":\"ROADS\",\"confidence\":0.9,\"modelVersion\":\"v2\"}"));
        verify(service).applyClassification(new Events.ReportClassified("r1", "ROADS", "HIGH", "ROADS", 0.9));

        listener.onEvent(message("intervention.status-changed",
                "{\"interventionId\":\"i1\",\"reportId\":\"r1\",\"agentId\":\"a1\",\"status\":\"DONE\"}"));
        verify(service).applyInterventionStatus(any());

        listener.onEvent(message("engagement.priority-boosted", "{\"reportId\":\"r1\",\"votes\":10}"));
        verify(service).applyPriorityBoost(new Events.PriorityBoosted("r1", 10));

        listener.onEvent(message("sla.breached", "{\"reportId\":\"r1\",\"departmentCode\":\"ROADS\",\"escalationLevel\":2}"));
        verify(service).applySlaBreach(any());
    }

    @Test
    void unreadableMessageGoesToDeadLetterQueue() {
        assertThatThrownBy(() -> listener.onEvent(message("report.classified", "not json")))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }

    @Test
    void eventForUnknownReportIsIgnored() {
        doThrow(new ReportNotFoundException("x")).when(service).applyPriorityBoost(any());
        assertThatCode(() -> listener.onEvent(message("engagement.priority-boosted", "{\"reportId\":\"x\"}")))
                .doesNotThrowAnyException();
    }
}
