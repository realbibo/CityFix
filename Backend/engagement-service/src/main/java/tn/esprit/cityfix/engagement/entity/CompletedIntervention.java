package tn.esprit.cityfix.engagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Copie locale de l'événement InterventionCompleted : ouvre la notation du signalement.
 * reportId est la clé primaire, donc recevoir deux fois le même événement ne change rien (idempotence).
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "completed_interventions")
public class CompletedIntervention {

    @Id
    @Column(name = "report_id")
    private String reportId;

    @Column(name = "intervention_id")
    private String interventionId;

    @Column(nullable = false)
    private Instant receivedAt;

    public CompletedIntervention(String reportId, String interventionId) {
        this.reportId = reportId;
        this.interventionId = interventionId;
        this.receivedAt = Instant.now();
    }
}
