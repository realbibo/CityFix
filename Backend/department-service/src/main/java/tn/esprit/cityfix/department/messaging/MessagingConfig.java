package tn.esprit.cityfix.department.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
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
 * Abonnement à InterventionStatusChanged sur l'exchange topic cityfix.events.
 * Actif seulement avec cityfix.messaging.enabled=true (EVENTS_ENABLED=true), pour démarrer sans RabbitMQ.
 * Après 3 échecs, le message part dans la dead-letter queue (&lt;queue&gt;.dlq).
 */
@Configuration
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class MessagingConfig {

    @Value("${cityfix.messaging.exchange}")
    private String exchangeName;

    @Value("${cityfix.messaging.intervention-status-queue}")
    private String queueName;

    @Value("${cityfix.messaging.intervention-status-routing-key}")
    private String routingKey;

    @Bean
    TopicExchange cityfixEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    TopicExchange deadLetterExchange() {
        return new TopicExchange(exchangeName + ".dlx", true, false);
    }

    @Bean
    Queue interventionStatusQueue() {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(exchangeName + ".dlx")
                .deadLetterRoutingKey(queueName + ".dlq")
                .build();
    }

    @Bean
    Queue interventionStatusDeadLetterQueue() {
        return QueueBuilder.durable(queueName + ".dlq").build();
    }

    @Bean
    Binding interventionStatusBinding() {
        return BindingBuilder.bind(interventionStatusQueue()).to(cityfixEventsExchange()).with(routingKey);
    }

    @Bean
    Binding interventionStatusDeadLetterBinding() {
        return BindingBuilder.bind(interventionStatusDeadLetterQueue()).to(deadLetterExchange()).with(queueName + ".dlq");
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
