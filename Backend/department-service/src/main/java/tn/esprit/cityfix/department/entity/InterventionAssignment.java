package tn.esprit.cityfix.department.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Intervention active (ASSIGNED ou IN_PROGRESS) et l'agent qui la porte.
 * L'événement ne donne que le nouveau statut : cette table permet de compter chaque intervention
 * une seule fois, de gérer une réaffectation et de libérer l'agent quand elle se termine.
 */
@Entity
@Table(name = "intervention_assignments")
public class InterventionAssignment {

    @Id
    @Column(name = "intervention_id", length = 64)
    private String interventionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private Agent agent;

    protected InterventionAssignment() {
    }

    public InterventionAssignment(String interventionId, Agent agent) {
        this.interventionId = interventionId;
        this.agent = agent;
    }

    public String getInterventionId() { return interventionId; }
    public Agent getAgent() { return agent; }

    public void setAgent(Agent agent) { this.agent = agent; }
}
