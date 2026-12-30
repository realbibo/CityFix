package tn.esprit.cityfix.report.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import tn.esprit.cityfix.report.domain.Category;
import tn.esprit.cityfix.report.domain.Priority;
import tn.esprit.cityfix.report.domain.Report;
import tn.esprit.cityfix.report.domain.ReportStatus;
import tn.esprit.cityfix.report.dto.CreateReportRequest;
import tn.esprit.cityfix.report.dto.UpdateStatusRequest;
import tn.esprit.cityfix.report.exception.ForbiddenException;
import tn.esprit.cityfix.report.exception.InvalidStatusTransitionException;
import tn.esprit.cityfix.report.exception.ReportNotFoundException;
import tn.esprit.cityfix.report.messaging.Events;
import tn.esprit.cityfix.report.messaging.ReportEventPublisher;
import tn.esprit.cityfix.report.repository.ReportRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    static final String SYSTEM = "system";

    private final ReportRepository repository;
    private final MongoTemplate mongo;
    private final ReportEventPublisher publisher;

    // ---------- API ----------

    public Report create(CreateReportRequest req, String citizenId) {
        Report r = new Report();
        r.setTitle(req.title().trim());
        r.setDescription(req.description().trim());
        r.setCategory(req.category());
        r.setPhotos(req.photos() == null ? new ArrayList<>() : new ArrayList<>(req.photos()));
        r.setLocation(new GeoJsonPoint(req.longitude(), req.latitude()));
        r.setAddress(req.address());
        r.setCitizenId(citizenId);
        r.changeStatus(ReportStatus.SUBMITTED, citizenId, "Signalement créé");

        // 1) on enregistre d'abord : le signalement n'est jamais perdu, même si RabbitMQ est arrêté
        Report saved = repository.save(r);
        // 2) puis on annonce ; en cas d'échec, l'outbox (ReportOutboxRelay) réessaiera
        markPublished(saved, publisher.publishCreated(saved));
        return saved;
    }

    public Report get(String id) {
        return repository.findById(id).orElseThrow(() -> new ReportNotFoundException(id));
    }

    /**
     * Recherche filtrée. Si near est fourni (« lat,lng »), résultats triés du plus proche au plus loin
     * dans un rayon de radiusKm.
     */
    public List<Report> search(ReportStatus status, Category category, String near, double radiusKm,
                               int page, int size) {
        List<Criteria> filters = new ArrayList<>();
        if (status != null) filters.add(Criteria.where("status").is(status));
        if (category != null) filters.add(Criteria.where("category").is(category));
        if (near != null && !near.isBlank()) {
            GeoJsonPoint point = parsePoint(near);
            filters.add(Criteria.where("location").nearSphere(point).maxDistance(radiusKm * 1000));
        }
        Query query = filters.isEmpty() ? new Query() : new Query(new Criteria().andOperator(filters));
        // $nearSphere trie déjà par distance ; sinon les plus récents d'abord
        query.with(near == null || near.isBlank()
                ? PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                : PageRequest.of(page, size));
        return mongo.find(query, Report.class);
    }

    public List<Report> findMine(String citizenId) {
        return repository.findByCitizenId(citizenId, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Report changeStatus(String id, UpdateStatusRequest req, String actor) {
        Report r = get(id);
        if (!r.getStatus().canMoveTo(req.status())) {
            throw new InvalidStatusTransitionException(r.getStatus(), req.status());
        }
        r.changeStatus(req.status(), actor, req.comment());
        return repository.save(r);
    }

    /** Le citoyen supprime son propre signalement tant qu'il n'est pas traité ; l'admin supprime tout. */
    public void delete(String id, String userId, boolean admin) {
        Report r = get(id);
        if (!admin) {
            if (userId == null || !userId.equals(r.getCitizenId())) {
                throw new ForbiddenException("Seul l'auteur du signalement ou un administrateur peut le supprimer.");
            }
            if (r.getStatus() != ReportStatus.SUBMITTED) {
                throw new InvalidStatusTransitionException(
                        "Un signalement déjà pris en charge (" + r.getStatus() + ") ne peut plus être supprimé.");
            }
        }
        repository.delete(r);
    }

    // ---------- Événements reçus ----------

    public void applyClassification(Events.ReportClassified e) {
        Report r = get(e.reportId());
        r.setCategory(parseEnum(Category.class, e.category(), r.getCategory()));
        r.setPriority(parseEnum(Priority.class, e.priority(), r.getPriority()));
        r.setDepartmentCode(e.departmentCode());
        r.setAiConfidence(e.confidence());
        if (r.getStatus().canMoveTo(ReportStatus.CLASSIFIED)) {
            r.changeStatus(ReportStatus.CLASSIFIED, "ai-classification-service",
                    String.format(Locale.ROOT, "Catégorie %s, priorité %s (confiance %.2f)",
                            r.getCategory(), r.getPriority(), e.confidence() == null ? 0.0 : e.confidence()));
        }
        repository.save(r);
    }

    /** Traduit le statut d'intervention : ASSIGNED/IN_PROGRESS → IN_PROGRESS, DONE → RESOLVED. */
    public void applyInterventionStatus(Events.InterventionStatusChanged e) {
        ReportStatus target = switch (e.status() == null ? "" : e.status()) {
            case "ASSIGNED", "IN_PROGRESS" -> ReportStatus.IN_PROGRESS;
            case "DONE" -> ReportStatus.RESOLVED;
            default -> null;
        };
        if (target == null) return;
        Report r = get(e.reportId());
        if (r.getStatus() == target) return; // déjà à jour (message rejoué)
        if (target == ReportStatus.RESOLVED && r.getStatus().canMoveTo(ReportStatus.IN_PROGRESS)) {
            r.changeStatus(ReportStatus.IN_PROGRESS, "intervention-service", "Intervention " + e.interventionId());
        }
        if (!r.getStatus().canMoveTo(target)) {
            log.warn("Intervention {} : transition {} → {} ignorée", e.interventionId(), r.getStatus(), target);
            return;
        }
        r.changeStatus(target, "intervention-service", "Intervention " + e.interventionId() + " : " + e.status());
        repository.save(r);
    }

    public void applyPriorityBoost(Events.PriorityBoosted e) {
        Report r = get(e.reportId());
        if (e.votes() != null) r.setVotes(e.votes());
        r.setPriority(r.getPriority().raise());
        repository.save(r);
    }

    public void applySlaBreach(Events.SlaBreached e) {
        Report r = get(e.reportId());
        r.setSlaBreached(true);
        r.setPriority(Priority.CRITICAL);
        repository.save(r);
    }

    // ---------- Outbox ----------

    public void markPublished(Report r, boolean published) {
        if (published) {
            r.setCreatedEventPublished(true);
            repository.save(r);
        }
    }

    // ---------- utilitaires ----------

    static GeoJsonPoint parsePoint(String near) {
        String[] parts = near.split(",");
        if (parts.length != 2) {
            throw new IllegalArgumentException("near doit être au format « latitude,longitude », ex. 36.8065,10.1815");
        }
        try {
            double lat = Double.parseDouble(parts[0].trim());
            double lng = Double.parseDouble(parts[1].trim());
            if (Math.abs(lat) > 90 || Math.abs(lng) > 180) {
                throw new IllegalArgumentException("Coordonnées hors limites : " + near);
            }
            return new GeoJsonPoint(lng, lat);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("near doit contenir deux nombres : " + near);
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, E fallback) {
        if (value == null) return fallback;
        try {
            return Enum.valueOf(type, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
