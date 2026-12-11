package tn.esprit.cityfix.sla.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.sla.dto.AlertDtos.AlertResponse;
import tn.esprit.cityfix.sla.entity.Alert;
import tn.esprit.cityfix.sla.entity.AlertChannel;
import tn.esprit.cityfix.sla.entity.AlertType;
import tn.esprit.cityfix.sla.exception.ApiException;
import tn.esprit.cityfix.sla.repository.AlertRepository;

import java.time.Clock;
import java.util.List;

@Service
@Transactional
public class AlertService {

    private final AlertRepository repository;
    private final AlertMailer mailer;
    private final Clock clock;

    public AlertService(AlertRepository repository, AlertMailer mailer, Clock clock) {
        this.repository = repository;
        this.mailer = mailer;
        this.clock = clock;
    }

    public Alert create(String recipientId, AlertChannel channel, AlertType type, String message, String reportId) {
        Alert alert = repository.save(new Alert(recipientId, channel, type, message, reportId, clock.instant()));
        if (channel == AlertChannel.EMAIL) {
            mailer.send(recipientId, "[CityFix] " + type + " - signalement " + reportId, message);
        }
        return alert;
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> forRecipient(String recipientId) {
        return repository.findByRecipientIdOrderByCreatedAtDesc(recipientId).stream().map(AlertResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> forReport(String reportId) {
        return repository.findByReportIdOrderByCreatedAtDesc(reportId).stream().map(AlertResponse::of).toList();
    }

    public AlertResponse markRead(Long id) {
        Alert alert = repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Alerte " + id + " introuvable"));
        alert.setRead(true);
        return AlertResponse.of(alert);
    }
}
