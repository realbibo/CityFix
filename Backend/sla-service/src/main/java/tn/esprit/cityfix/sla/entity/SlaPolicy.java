package tn.esprit.cityfix.sla.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Règle de délai : pour une catégorie (code du département : ROADS, LIGHTING, WASTE, WATER, GREEN)
 * et une priorité, le délai maximal de résolution et le seuil d'alerte.
 */
@Entity
@Table(name = "sla_policy",
        uniqueConstraints = @UniqueConstraint(name = "uk_sla_policy_category_priority",
                columnNames = {"category", "priority"}))
public class SlaPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    /** Délai maximal, en heures (en minutes avec le profil demo). */
    @Column(name = "max_delay_hours", nullable = false)
    private int maxDelayHours;

    /** Part du délai (0 à 1) au-delà de laquelle le signalement passe AT_RISK. */
    @Column(name = "warning_threshold", nullable = false)
    private double warningThreshold;

    protected SlaPolicy() {
    }

    public SlaPolicy(String category, Priority priority, int maxDelayHours, double warningThreshold) {
        this.category = category;
        this.priority = priority;
        this.maxDelayHours = maxDelayHours;
        this.warningThreshold = warningThreshold;
    }

    public Long getId() { return id; }
    public String getCategory() { return category; }
    public Priority getPriority() { return priority; }
    public int getMaxDelayHours() { return maxDelayHours; }
    public void setMaxDelayHours(int maxDelayHours) { this.maxDelayHours = maxDelayHours; }
    public double getWarningThreshold() { return warningThreshold; }
    public void setWarningThreshold(double warningThreshold) { this.warningThreshold = warningThreshold; }
}
