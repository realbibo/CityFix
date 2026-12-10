package tn.esprit.cityfix.report.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.report.domain.Report;

@Slf4j
@Component
public class ReportEventPublisher {

    private final RabbitTemplate rabbit;
    private final String exchange;

    public ReportEventPublisher(RabbitTemplate rabbit, @Value("${cityfix.messaging.exchange}") String exchange) {
        this.rabbit = rabbit;
        this.exchange = exchange;
    }

    /** @return true si le message est parti, false si RabbitMQ est injoignable (l'outbox réessaiera). */
    public boolean publishCreated(Report r) {
        var event = new Events.ReportCreated(r.getId(), r.getTitle(), r.getDescription(),
                r.getCategory() == null ? null : r.getCategory().name(), r.getPhotos(),
                r.getLocation() == null ? null : r.getLocation().getY(),
                r.getLocation() == null ? null : r.getLocation().getX(),
                r.getCitizenId(), r.getCreatedAt());
        try {
            rabbit.convertAndSend(exchange, Events.REPORT_CREATED, event);
            log.info("ReportCreated publié pour {}", r.getId());
            return true;
        } catch (AmqpException e) {
            log.warn("RabbitMQ indisponible, ReportCreated {} gardé dans l'outbox : {}", r.getId(), e.getMessage());
            return false;
        }
    }
}
