package tn.esprit.cityfix.sla.messaging;

/**
 * Publication des événements du service SLA. Deux implémentations :
 * RabbitMQ quand cityfix.messaging.enabled=true, sinon un simple journal (le service tourne sans RabbitMQ).
 */
public interface SlaEventPublisher {

    void slaBreached(Events.SlaBreached event);
}
