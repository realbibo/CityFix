package tn.esprit.cityfix.engagement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Outbox de l'événement PriorityBoosted, écrite dans la même transaction que le vote.
 * - Une ligne par signalement : la priorité n'est relevée qu'une fois, même si les votes repassent sous le seuil.
 * - published = false tant que RabbitMQ n'a pas reçu l'événement : PriorityBoostRelay réessaie.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "priority_boosts")
public class PriorityBoost {

    @Id
    @Column(name = "report_id")
    private String reportId;

    @Column(nullable = false)
    private long votes;

    @Column(nullable = false)
    private boolean published;

    @Column(nullable = false)
    private Instant createdAt;

    public void markPublished() {
        published = true;
    }
}
