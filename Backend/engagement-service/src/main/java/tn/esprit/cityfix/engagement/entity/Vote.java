package tn.esprit.cityfix.engagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Un vote par citoyen et par signalement, garanti par la contrainte UNIQUE de la base. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "votes", uniqueConstraints = @UniqueConstraint(
        name = "uk_vote_report_citizen", columnNames = {"report_id", "citizen_id"}))
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant MongoDB du signalement (report-service) : référence par id, pas de clé étrangère. */
    @Column(name = "report_id", nullable = false)
    private String reportId;

    /** Identifiant Keycloak (claim sub) du citoyen. */
    @Column(name = "citizen_id", nullable = false)
    private String citizenId;

    @Column(nullable = false)
    private Instant createdAt;

    public Vote(String reportId, String citizenId) {
        this.reportId = reportId;
        this.citizenId = citizenId;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
