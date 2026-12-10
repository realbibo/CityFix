package tn.esprit.cityfix.report.domain;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document("reports")
@Getter
@Setter
@NoArgsConstructor
public class Report {

    @Id
    private String id;

    private String title;
    private String description;

    /** Choisie par le citoyen ou détectée par l'IA (ReportClassified). */
    private Category category;
    private Priority priority = Priority.MEDIUM;
    private String departmentCode;
    /** Confiance de la classification IA (0..1), null tant que l'IA n'a pas répondu. */
    private Double aiConfidence;

    private List<String> photos = new ArrayList<>();

    /** GeoJSON [longitude, latitude] ; index 2dsphere pour « problèmes près de moi ». */
    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint location;
    private String address;

    @Indexed
    private ReportStatus status = ReportStatus.SUBMITTED;
    private List<StatusChange> history = new ArrayList<>();

    @Indexed
    private String citizenId;

    private int votes;
    private boolean slaBreached;

    /** Outbox : false tant que ReportCreated n'a pas été publié sur RabbitMQ. */
    @Indexed
    private boolean createdEventPublished;

    @CreatedDate
    private Instant createdAt;
    @LastModifiedDate
    private Instant updatedAt;
    @Version
    private Long version;

    /** Change le statut et l'ajoute à l'historique. Le contrôle de transition est fait par le service. */
    public void changeStatus(ReportStatus newStatus, String by, String comment) {
        this.status = newStatus;
        this.history.add(new StatusChange(newStatus, Instant.now(), by, comment));
    }
}
