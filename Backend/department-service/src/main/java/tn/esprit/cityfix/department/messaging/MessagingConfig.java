package tn.esprit.cityfix.department.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Déclare la file de department-service et ses bindings, avec les mêmes arguments que
 * docker/rabbitmq/definitions.json : la déclaration est idempotente, et le service fonctionne
 * aussi avec un RabbitMQ vide. Un message en échec après les tentatives part dans cityfix.dlq.
 * Actif seulement avec cityfix.messaging.enabled=true (EVENTS_ENABLED=true).
 */
@Configuration
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class MessagingConfig {

    /** Clé de routage publiée par intervention-service. */
    public static final String INTERVENTION_STATUS_CHANGED = "intervention.status-changed";

    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    Declarables departmentTopology(@Value("${cityfix.messaging.exchange}") String exchange,
                                   @Value("${cityfix.messaging.dead-letter-exchange}") String dlx,
                                   @Value("${cityfix.messaging.queue}") String queueName) {
        TopicExchange events = new TopicExchange(exchange, true, false);
        FanoutExchange deadLetters = new FanoutExchange(dlx, true, false);
        Queue dlq = QueueBuilder.durable("cityfix.dlq").withArgument("x-queue-type", "classic").build();
        Queue queue = QueueBuilder.durable(queueName)
                .withArgument("x-dead-letter-exchange", dlx)
                .withArgument("x-queue-type", "classic")
                .build();
        return new Declarables(events, deadLetters, dlq, queue,
                BindingBuilder.bind(dlq).to(deadLetters),
                BindingBuilder.bind(queue).to(events).with(INTERVENTION_STATUS_CHANGED));
    }
}
