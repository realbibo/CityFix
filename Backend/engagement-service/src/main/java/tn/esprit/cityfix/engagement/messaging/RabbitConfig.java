package tn.esprit.cityfix.engagement.messaging;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Mêmes arguments que docker/rabbitmq/definitions.json : la déclaration est idempotente,
 * et le service fonctionne aussi avec un RabbitMQ vide.
 * Pas de Jackson2JsonMessageConverter : il ajoute un en-tête __TypeId__ avec le nom de la classe Java,
 * que les autres services ne possèdent pas (le message finirait dans la dead-letter queue).
 */
@Configuration
public class RabbitConfig {

    @Bean
    Declarables engagementTopology(@Value("${cityfix.messaging.exchange}") String exchange,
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
                BindingBuilder.bind(queue).to(events).with(Events.INTERVENTION_COMPLETED));
    }
}
