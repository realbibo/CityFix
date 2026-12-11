package tn.esprit.cityfix.sla.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Envoie les alertes EMAIL (MailHog en local) quand cityfix.sla.mail.enabled=true.
 * Un e-mail qui échoue n'annule rien : l'alerte reste enregistrée et visible dans l'application.
 */
@Component
public class AlertMailer {

    private static final Logger log = LoggerFactory.getLogger(AlertMailer.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean enabled;
    private final String from;

    public AlertMailer(ObjectProvider<JavaMailSender> mailSender,
                       @Value("${cityfix.sla.mail.enabled:false}") boolean enabled,
                       @Value("${cityfix.sla.mail.from:sla@cityfix.tn}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    public void send(String to, String subject, String body) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!enabled || sender == null) {
            return;
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(body);
            sender.send(mail);
        } catch (MailException e) {
            log.warn("E-mail d'alerte non envoyé à {} : {}", to, e.getMessage());
        }
    }
}
