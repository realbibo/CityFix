package tn.esprit.cityfix.sla.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.esprit.cityfix.sla.client.DepartmentClient;
import tn.esprit.cityfix.sla.client.DepartmentDto;
import tn.esprit.cityfix.sla.client.DepartmentNotFoundException;
import tn.esprit.cityfix.sla.client.DepartmentUnavailableException;
import tn.esprit.cityfix.sla.entity.Alert;
import tn.esprit.cityfix.sla.entity.AlertChannel;
import tn.esprit.cityfix.sla.entity.AlertType;
import tn.esprit.cityfix.sla.entity.SlaTracker;
import tn.esprit.cityfix.sla.messaging.Events;
import tn.esprit.cityfix.sla.messaging.SlaEventPublisher;

/**
 * Qui prévenir, et comment, quand un signalement prend du retard :
 * - AT_RISK : alerte dans l'application pour le département ;
 * - niveau 1 (échéance dépassée) : e-mail au responsable du département (trouvé par OpenFeign) + SlaBreached ;
 * - niveau 2 et plus : alerte à l'administrateur + SlaBreached.
 * Appelé à l'intérieur des transactions de {@link SlaTrackerService}.
 */
@Service
public class EscalationService {

    private static final Logger log = LoggerFactory.getLogger(EscalationService.class);

    private final DepartmentClient departmentClient;
    private final AlertService alertService;
    private final SlaEventPublisher publisher;

    public EscalationService(DepartmentClient departmentClient, AlertService alertService,
                             SlaEventPublisher publisher) {
        this.departmentClient = departmentClient;
        this.alertService = alertService;
        this.publisher = publisher;
    }

    public void warn(SlaTracker t) {
        alertService.create(Alert.department(departmentOf(t)), AlertChannel.IN_APP, AlertType.SLA_AT_RISK,
                "Signalement %s (%s, %s) : échéance le %s".formatted(
                        t.getReportId(), t.getCategory(), t.getPriority(), t.getDeadline()),
                t.getReportId());
    }

    /** Monte le niveau d'escalade, annonce le retard et prévient la bonne personne. */
    public void escalate(SlaTracker t, int level) {
        t.setEscalationLevel(level);
        publisher.slaBreached(new Events.SlaBreached(t.getReportId(), departmentOf(t), level));
        if (level == 1) {
            notifyDepartment(t);
        } else {
            alertService.create(Alert.ADMIN, AlertChannel.IN_APP, AlertType.SLA_ESCALATED,
                    "Escalade niveau %d : signalement %s toujours non résolu (échéance %s, département %s)"
                            .formatted(level, t.getReportId(), t.getDeadline(), departmentOf(t)),
                    t.getReportId());
        }
    }

    /**
     * Prévient le responsable du département. Appel SYNCHRONE : sans la réponse de department-service,
     * on ne sait pas à qui écrire. S'il est injoignable, l'escalade reste en attente et sera relancée.
     *
     * @return vrai si le département a été prévenu (ou n'existe pas), faux si l'escalade reste en attente
     */
    public boolean notifyDepartment(SlaTracker t) {
        String code = departmentOf(t);
        String message = "Retard SLA : signalement %s (%s, %s), échéance dépassée le %s"
                .formatted(t.getReportId(), t.getCategory(), t.getPriority(), t.getDeadline());
        try {
            DepartmentDto department = departmentClient.getDepartment(code);
            if (department != null && department.email() != null && !department.email().isBlank()) {
                alertService.create(department.email(), AlertChannel.EMAIL, AlertType.SLA_BREACHED, message,
                        t.getReportId());
            }
            alertService.create(Alert.department(code), AlertChannel.IN_APP, AlertType.SLA_BREACHED, message,
                    t.getReportId());
            t.setEscalationPending(false);
            return true;
        } catch (DepartmentNotFoundException e) {
            alertService.create(Alert.ADMIN, AlertChannel.IN_APP, AlertType.SLA_BREACHED,
                    message + " ; département " + code + " inconnu", t.getReportId());
            t.setEscalationPending(false);
            return true;
        } catch (DepartmentUnavailableException e) {
            if (!t.isEscalationPending()) {
                log.warn("Escalade de {} en attente : {}", t.getReportId(), e.getMessage());
                alertService.create(Alert.ADMIN, AlertChannel.IN_APP, AlertType.ESCALATION_PENDING,
                        message + " ; service Département injoignable, escalade relancée au prochain contrôle",
                        t.getReportId());
            }
            t.setEscalationPending(true);
            return false;
        }
    }

    private static String departmentOf(SlaTracker t) {
        return t.getDepartmentCode() != null ? t.getDepartmentCode() : t.getCategory();
    }
}
