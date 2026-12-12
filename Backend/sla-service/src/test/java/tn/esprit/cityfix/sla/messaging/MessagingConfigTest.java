package tn.esprit.cityfix.sla.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** sla.breached doit être un JSON neutre, lisible par n'importe quel service (Java ou non). */
class MessagingConfigTest {

    @Test
    void sla_breached_is_sent_as_plain_json_without_java_type_header() {
        Message message = new MessagingConfig().jsonMessageConverter(new ObjectMapper())
                .toMessage(new Events.SlaBreached("r-1", "ROADS", 1), new MessageProperties());

        assertThat(message.getMessageProperties().getHeaders()).doesNotContainKey("__TypeId__");
        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        assertThat(new String(message.getBody(), StandardCharsets.UTF_8))
                .isEqualTo("{\"reportId\":\"r-1\",\"departmentCode\":\"ROADS\",\"escalationLevel\":1}");
    }
}
