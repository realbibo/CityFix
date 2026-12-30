package tn.esprit.cityfix.engagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Note de satisfaction (1 à 5) donnée une fois l'intervention terminée. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "feedbacks", uniqueConstraints = @UniqueConstraint(
        name = "uk_feedback_report_citizen", columnNames = {"report_id", "citizen_id"}))
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_id", nullable = false)
    private String reportId;

    /** Connu si InterventionCompleted a été reçu ; null si le signalement a été résolu sans cet événement. */
    @Column(name = "intervention_id")
    private String interventionId;

    @Column(name = "citizen_id", nullable = false)
    private String citizenId;

    /** Copié du signalement : permet les statistiques par département sans appeler un autre service. */
    private String departmentCode;

    @Column(nullable = false)
    private int rating;

    @Column(length = 2000)
    private String comment;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant updatedAt;

    public Feedback(String reportId, String interventionId, String citizenId, String departmentCode,
                    int rating, String comment) {
        this.reportId = reportId;
        this.interventionId = interventionId;
        this.citizenId = citizenId;
        this.departmentCode = departmentCode;
        this.rating = rating;
        this.comment = clean(comment);
    }

    public void edit(int newRating, String newComment) {
        rating = newRating;
        comment = clean(newComment);
        updatedAt = Instant.now();
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
