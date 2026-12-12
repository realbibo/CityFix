package tn.esprit.cityfix.sla.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.ClassMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Déclare la file de sla-service et ses bindings, avec les mêmes arguments que
 * docker/rabbitmq/definitions.json : la déclaration est idempotente, et le service fonctionne
 * aussi avec un RabbitMQ vide. Un message en échec après les tentatives part dans cityfix.dlq.
 * Actif seulement avec cityfix.messaging.enabled=true (EVENTS_ENABLED=true).
 */
@Configuration
@ConditionalOnProperty(name = "cityfix.messaging.enabled", havingValue = "true")
public class MessagingConfig {

    /**
     * JSON « neutre » : pas d'en-tête __TypeId__ avec le nom de la classe Java de ce service.
     * Le contrat entre services est le JSON seul ; avec cet en-tête, un consommateur Java
     * (ex. report-service) cherchait la classe tn.esprit.cityfix.sla...SlaBreached, ne la trouvait pas
     * et rejetait le message dans la dead-letter queue.
     */
    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        converter.setClassMapper(new ClassMapper() {
            @Override
            public void fromClass(Class<?> clazz, MessageProperties properties) {
                // aucun en-tête de type : seul le contenu JSON fait foi
            }

            @Override
            public Class<?> toClass(MessageProperties properties) {
                return Object.class;
            }
        });
        return converter;
    }

    @Bean
    Declarables slaTopology(@Value("${cityfix.messaging.exchange}") String exchange,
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
                BindingBuilder.bind(queue).to(events).with(Events.REPORT_CLASSIFIED),
                BindingBuilder.bind(queue).to(events).with(Events.INTERVENTION_STATUS_CHANGED),
                BindingBuilder.bind(queue).to(events).with(Events.INTERVENTION_COMPLETED));
    }
}
