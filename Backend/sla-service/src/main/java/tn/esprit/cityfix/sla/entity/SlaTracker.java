package tn.esprit.cityfix.sla.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * Le « chronomètre » d'un signalement. Un seul tracker par signalement (reportId unique) :
 * un événement ReportClassified reçu deux fois ne crée pas de doublon.
 * L'index (status, deadline) permet au contrôle planifié de retrouver vite les retards.
 */
@Entity
@Table(name = "sla_tracker",
        uniqueConstraints = @UniqueConstraint(name = "uk_sla_tracker_report", columnNames = "report_id"),
        indexes = @Index(name = "idx_sla_tracker_status_deadline", columnList = "status, deadline"))
public class SlaTracker {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du signalement dans report-service (référence par ID, jamais de jointure). */
    @Column(name = "report_id", nullable = false, length = 64)
    private String reportId;

    @Column(nullable = false, length = 30)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    @Column(name = "department_code", length = 30)
    private String departmentCode;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    /** Moment où le signalement passe AT_RISK. */
    @Column(name = "warning_at", nullable = false)
    private Instant warningAt;

    @Column(nullable = false)
    private Instant deadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SlaStatus status = SlaStatus.ON_TRACK;

    @Column(name = "escalation_level", nullable = false)
    private int escalationLevel;

    /** Vrai si le département n'a pas pu être joint : l'escalade sera relancée au prochain contrôle. */
    @Column(name = "escalation_pending", nullable = false)
    private boolean escalationPending;

    @Column(name = "last_intervention_status", length = 20)
    private String lastInterventionStatus;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    /** Verrou optimiste : deux mises à jour concurrentes ne s'écrasent pas. */
    @Version
    private long version;

    protected SlaTracker() {
    }

    public SlaTracker(String reportId, String category, Priority priority, String departmentCode,
                      Instant startedAt, Instant warningAt, Instant deadline) {
        this.reportId = reportId;
        this.category = category;
        this.priority = priority;
        this.departmentCode = departmentCode;
        this.startedAt = startedAt;
        this.warningAt = warningAt;
        this.deadline = deadline;
    }

    public boolean isClosed() {
        return resolvedAt != null;
    }

    public Long getId() { return id; }
    public String getReportId() { return reportId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public String getDepartmentCode() { return departmentCode; }
    public void setDepartmentCode(String departmentCode) { this.departmentCode = departmentCode; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getWarningAt() { return warningAt; }
    public void setWarningAt(Instant warningAt) { this.warningAt = warningAt; }
    public Instant getDeadline() { return deadline; }
    public void setDeadline(Instant deadline) { this.deadline = deadline; }
    public SlaStatus getStatus() { return status; }
    public void setStatus(SlaStatus status) { this.status = status; }
    public int getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(int escalationLevel) { this.escalationLevel = escalationLevel; }
    public boolean isEscalationPending() { return escalationPending; }
    public void setEscalationPending(boolean escalationPending) { this.escalationPending = escalationPending; }
    public String getLastInterventionStatus() { return lastInterventionStatus; }
    public void setLastInterventionStatus(String lastInterventionStatus) { this.lastInterventionStatus = lastInterventionStatus; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
