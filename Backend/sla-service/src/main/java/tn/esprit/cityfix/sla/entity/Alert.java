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

import java.time.Instant;

/**
 * Alerte affichée dans la cloche de l'application (IN_APP) ou destinée à un e-mail (EMAIL).
 * Destinataires : un utilisateur (son id Keycloak), un département ("department:ROADS")
 * ou l'administration ("admin").
 */
@Entity
@Table(name = "alert", indexes = @Index(name = "idx_alert_recipient", columnList = "recipient_id"))
public class Alert {

    public static final String ADMIN = "admin";

    public static String department(String code) {
        return "department:" + code;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_id", nullable = false, length = 150)
    private String recipientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AlertChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AlertType type;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "report_id", length = 64)
    private String reportId;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Alert() {
    }

    public Alert(String recipientId, AlertChannel channel, AlertType type, String message, String reportId,
                 Instant createdAt) {
        this.recipientId = recipientId;
        this.channel = channel;
        this.type = type;
        this.message = message;
        this.reportId = reportId;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getRecipientId() { return recipientId; }
    public AlertChannel getChannel() { return channel; }
    public AlertType getType() { return type; }
    public String getMessage() { return message; }
    public String getReportId() { return reportId; }
    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
    public Instant getCreatedAt() { return createdAt; }
}
