package tn.esprit.cityfix.engagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "comments", indexes = @Index(name = "ix_comment_report", columnList = "report_id"))
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "report_id", nullable = false)
    private String reportId;

    @Column(name = "citizen_id", nullable = false)
    private String citizenId;

    /** Nom affiché (preferred_username), copié à la création pour ne pas interroger Keycloak à chaque lecture. */
    private String authorName;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant updatedAt;

    public Comment(String reportId, String citizenId, String authorName, String content) {
        this.reportId = reportId;
        this.citizenId = citizenId;
        this.authorName = authorName;
        this.content = content.trim();
    }

    public void edit(String newContent) {
        content = newContent.trim();
        updatedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
