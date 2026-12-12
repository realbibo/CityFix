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
import jakarta.persistence.UniqueConstraint;

/** Zone d'intervention d'un département (un quartier, un secteur). */
@Entity
@Table(name = "zones",
        uniqueConstraints = @UniqueConstraint(name = "uk_zone_name_department", columnNames = {"name", "department_id"}))
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 100)
    private String district;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    protected Zone() {
    }

    public Zone(String name, String district, Department department) {
        this.name = name;
        this.district = district;
        this.department = department;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDistrict() { return district; }
    public Department getDepartment() { return department; }

    public void setName(String name) { this.name = name; }
    public void setDistrict(String district) { this.district = district; }
}
