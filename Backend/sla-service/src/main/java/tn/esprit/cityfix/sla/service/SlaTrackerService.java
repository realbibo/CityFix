package tn.esprit.cityfix.sla.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.sla.config.SlaProperties;
import tn.esprit.cityfix.sla.dto.TrackerDtos.CheckReport;
import tn.esprit.cityfix.sla.dto.TrackerDtos.StartTrackingRequest;
import tn.esprit.cityfix.sla.dto.TrackerDtos.TrackerResponse;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaStatus;
import tn.esprit.cityfix.sla.entity.SlaTracker;
import tn.esprit.cityfix.sla.exception.ApiException;
import tn.esprit.cityfix.sla.repository.SlaTrackerRepository;
import tn.esprit.cityfix.sla.service.SlaPolicyService.SlaTerms;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * Cœur du service : le cycle de vie d'un SlaTracker.
 * ON_TRACK → AT_RISK → BREACHED, ou MET si l'intervention se termine avant l'échéance.
 */
@Service
@Transactional
public class SlaTrackerService {

    private static final Logger log = LoggerFactory.getLogger(SlaTrackerService.class);

    private final SlaTrackerRepository repository;
    private final SlaPolicyService policyService;
    private final EscalationService escalationService;
    private final SlaProperties properties;
    private final Clock clock;

    public SlaTrackerService(SlaTrackerRepository repository, SlaPolicyService policyService,
                             EscalationService escalationService, SlaProperties properties, Clock clock) {
        this.repository = repository;
        this.policyService = policyService;
        this.escalationService = escalationService;
        this.properties = properties;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- démarrage du suivi

    /** POST /api/sla/trackers : un signalement déjà suivi → 409. */
    public TrackerResponse start(StartTrackingRequest request) {
        if (repository.existsByReportId(request.reportId())) {
            throw ApiException.conflict("Le signalement " + request.reportId() + " est déjà suivi");
        }
        SlaTracker tracker = create(request.reportId(), request.category(), request.priority(),
                request.departmentCode());
        return TrackerResponse.of(tracker, clock.instant());
    }

    /**
     * Réaction à ReportClassified. Idempotent : un événement reçu deux fois ne crée pas de doublon.
     * Une reclassification (revue manuelle de l'IA) recalcule l'échéance tant que le suivi n'est pas clos.
     */
    public void onReportClassified(String reportId, String category, String priority, String departmentCode) {
        if (reportId == null || reportId.isBlank()) {
            log.warn("ReportClassified sans reportId : ignoré");
            return;
        }
        Priority prio = parsePriority(priority);
        String cat = SlaPolicyService.normalize(category);
        repository.findByReportId(reportId).ifPresentOrElse(
                existing -> reclassify(existing, cat, prio, departmentCode),
                () -> create(reportId, cat, prio, departmentCode));
    }

    private SlaTracker create(String reportId, String category, Priority priority, String departmentCode) {
        Instant now = clock.instant();
        SlaTerms terms = policyService.termsFor(category, priority);
        String dept = departmentCode == null || departmentCode.isBlank() ? category : departmentCode;
        SlaTracker tracker = repository.save(new SlaTracker(reportId, category, priority, dept, now,
                warningAt(now, terms), now.plus(terms.delay())));
        log.info("Suivi SLA démarré pour {} ({}, {}) : échéance {}", reportId, category, priority,
                tracker.getDeadline());
        return tracker;
    }

    private void reclassify(SlaTracker t, String category, Priority priority, String departmentCode) {
        if (t.isClosed() || (t.getCategory().equals(category) && t.getPriority() == priority)) {
            return; // doublon de l'événement, ou suivi déjà clos : rien à faire
        }
        SlaTerms terms = policyService.termsFor(category, priority);
        t.setCategory(category);
        t.setPriority(priority);
        if (departmentCode != null && !departmentCode.isBlank()) {
            t.setDepartmentCode(departmentCode);
        }
        t.setWarningAt(warningAt(t.getStartedAt(), terms));
        t.setDeadline(t.getStartedAt().plus(terms.delay()));
        if (t.getStatus() != SlaStatus.BREACHED) {
            Instant now = clock.instant();
            t.setStatus(now.isBefore(t.getWarningAt()) ? SlaStatus.ON_TRACK : SlaStatus.AT_RISK);
        }
        log.info("Suivi SLA de {} reclassé ({}, {}) : nouvelle échéance {}", t.getReportId(), category, priority,
                t.getDeadline());
    }

    // ---------------------------------------------------------------- avancement de l'intervention

    public void onInterventionStatusChanged(String reportId, String status) {
        repository.findByReportId(reportId).ifPresentOrElse(t -> {
            t.setLastInterventionStatus(status);
            if ("DONE".equalsIgnoreCase(status)) {
                close(t, clock.instant());
            }
        }, () -> log.debug("InterventionStatusChanged pour {} sans suivi SLA : ignoré", reportId));
    }

    public void onInterventionCompleted(String reportId, Instant completedAt) {
        repository.findByReportId(reportId).ifPresentOrElse(
                t -> close(t, completedAt != null ? completedAt : clock.instant()),
                () -> log.debug("InterventionCompleted pour {} sans suivi SLA : ignoré", reportId));
    }

    /** Clôture : MET si la réparation est arrivée à temps, sinon le suivi reste BREACHED. */
    private void close(SlaTracker t, Instant resolvedAt) {
        if (t.isClosed()) {
            return;
        }
        t.setResolvedAt(resolvedAt);
        t.setEscalationPending(false);
        t.setStatus(resolvedAt.isAfter(t.getDeadline()) ? SlaStatus.BREACHED : SlaStatus.MET);
        log.info("Suivi SLA de {} clos : {}", t.getReportId(), t.getStatus());
    }

    // ---------------------------------------------------------------- contrôle planifié

    /**
     * Le temps qui passe ne produit aucun événement : ce contrôle, lancé toutes les 5 minutes
     * par {@code SlaMonitor} (ou à la demande), détecte les retards.
     */
    public CheckReport checkDeadlines() {
        Instant now = clock.instant();

        // 1. Escalades en attente (département injoignable lors d'un contrôle précédent) : on relance.
        int retried = 0;
        for (SlaTracker t : repository.findByStatusAndEscalationPendingTrueAndResolvedAtIsNull(SlaStatus.BREACHED)) {
            if (escalationService.notifyDepartment(t)) {
                retried++;
            }
        }

        // 2. Seuil d'alerte dépassé → AT_RISK.
        int atRisk = 0;
        for (SlaTracker t : repository.findByStatusAndWarningAtLessThanEqualAndDeadlineAfter(
                SlaStatus.ON_TRACK, now, now)) {
            t.setStatus(SlaStatus.AT_RISK);
            escalationService.warn(t);
            atRisk++;
        }

        // 3. Échéance dépassée → BREACHED + escalade niveau 1.
        int breached = 0;
        for (SlaTracker t : repository.findByStatusInAndResolvedAtIsNullAndDeadlineLessThanEqual(
                List.of(SlaStatus.ON_TRACK, SlaStatus.AT_RISK), now)) {
            t.setStatus(SlaStatus.BREACHED);
            escalationService.escalate(t, 1);
            breached++;
        }

        // 4. Toujours en retard longtemps après l'échéance → escalade niveau 2 (administrateur).
        int toAdmin = 0;
        for (SlaTracker t : repository.findByStatusAndEscalationLevelAndResolvedAtIsNullAndDeadlineLessThanEqual(
                SlaStatus.BREACHED, 1, now.minus(properties.getSecondEscalationAfter()))) {
            escalationService.escalate(t, 2);
            toAdmin++;
        }

        return new CheckReport(atRisk, breached, retried, toAdmin);
    }

    // ---------------------------------------------------------------- escalade manuelle et lecture

    /** PATCH /api/sla/trackers/{id}/escalate : impossible sur un suivi déjà clos (409). */
    public TrackerResponse escalate(Long id) {
        SlaTracker t = repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Suivi SLA " + id + " introuvable"));
        if (t.isClosed()) {
            throw ApiException.conflict("Le suivi " + id + " est déjà clos (" + t.getStatus() + ") : pas d'escalade");
        }
        escalationService.escalate(t, t.getEscalationLevel() + 1);
        return TrackerResponse.of(t, clock.instant());
    }

    @Transactional(readOnly = true)
    public TrackerResponse findByReportId(String reportId) {
        return repository.findByReportId(reportId)
                .map(t -> TrackerResponse.of(t, clock.instant()))
                .orElseThrow(() -> ApiException.notFound("Aucun suivi SLA pour le signalement " + reportId));
    }

    @Transactional(readOnly = true)
    public List<TrackerResponse> search(SlaStatus status, String departmentCode) {
        Instant now = clock.instant();
        return repository.search(status, blankToNull(departmentCode)).stream()
                .map(t -> TrackerResponse.of(t, now)).toList();
    }

    /** Retards en cours (BREACHED et non résolus), pour le tableau de bord. */
    @Transactional(readOnly = true)
    public List<TrackerResponse> breaches(String departmentCode) {
        Instant now = clock.instant();
        return repository.search(SlaStatus.BREACHED, blankToNull(departmentCode)).stream()
                .filter(t -> !t.isClosed())
                .map(t -> TrackerResponse.of(t, now)).toList();
    }

    // ---------------------------------------------------------------- utilitaires

    private static Instant warningAt(Instant start, SlaTerms terms) {
        return start.plus(Duration.ofMillis(Math.round(terms.delay().toMillis() * terms.warningThreshold())));
    }

    private static Priority parsePriority(String value) {
        try {
            return value == null ? Priority.MEDIUM : Priority.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Priority.MEDIUM;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}
