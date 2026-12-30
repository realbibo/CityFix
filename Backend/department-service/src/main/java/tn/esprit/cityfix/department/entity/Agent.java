package tn.esprit.cityfix.department.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Agent terrain d'un département, avec sa disponibilité et sa charge actuelle. */
@Entity
@Table(name = "agents")
public class Agent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'utilisateur dans Keycloak. */
    @Column(name = "keycloak_id", nullable = false, unique = true, length = 64)
    private String keycloakId;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private Zone zone;

    @Column(nullable = false)
    private boolean available = true;

    /** Nombre d'interventions en cours (ASSIGNED ou IN_PROGRESS). */
    @Column(name = "active_jobs", nullable = false)
    private int activeJobs = 0;

    protected Agent() {
    }

    public Agent(String keycloakId, String fullName, Department department, Zone zone) {
        this.keycloakId = keycloakId;
        this.fullName = fullName;
        this.department = department;
        this.zone = zone;
    }

    public void incrementActiveJobs() {
        activeJobs++;
    }

    public void decrementActiveJobs() {
        if (activeJobs > 0) {
            activeJobs--;
        }
    }

    public Long getId() { return id; }
    public String getKeycloakId() { return keycloakId; }
    public String getFullName() { return fullName; }
    public Department getDepartment() { return department; }
    public Zone getZone() { return zone; }
    public boolean isAvailable() { return available; }
    public int getActiveJobs() { return activeJobs; }

    public void setAvailable(boolean available) { this.available = available; }
}
