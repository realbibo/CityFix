package tn.esprit.cityfix.report.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Déclare l'exchange, la file et les bindings de report-service.
 * Mêmes arguments que docker/rabbitmq/definitions.json : la déclaration est idempotente,
 * et le service fonctionne aussi avec un RabbitMQ vide.
 */
@Configuration
public class RabbitConfig {

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    Declarables reportTopology(@Value("${cityfix.messaging.exchange}") String exchange,
                               @Value("${cityfix.messaging.dead-letter-exchange}") String dlx,
                               @Value("${cityfix.messaging.queue}") String queueName) {
        TopicExchange events = new TopicExchange(exchange, true, false);
        FanoutExchange deadLetters = new FanoutExchange(dlx, true, false);
        Queue dlq = QueueBuilder.durable("cityfix.dlq").withArgument("x-queue-type", "classic").build();
        Queue queue = QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlx)
                .withArgument("x-queue-type", "classic")
                .build();

        List<org.springframework.amqp.core.Declarable> all = new ArrayList<>(List.of(events, deadLetters, dlq, queue,
                BindingBuilder.bind(dlq).to(deadLetters)));
        for (String key : List.of(Events.REPORT_CLASSIFIED, Events.INTERVENTION_STATUS_CHANGED,
                Events.PRIORITY_BOOSTED, Events.SLA_BREACHED)) {
            Binding b = BindingBuilder.bind(queue).to(events).with(key);
            all.add(b);
        }
        return new Declarables(all);
    }
}
