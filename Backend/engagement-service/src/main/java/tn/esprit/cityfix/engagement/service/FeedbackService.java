package tn.esprit.cityfix.engagement.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.engagement.client.ReportClient;
import tn.esprit.cityfix.engagement.client.ReportDto;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.dto.FeedbackDtos;
import tn.esprit.cityfix.engagement.entity.CompletedIntervention;
import tn.esprit.cityfix.engagement.entity.Feedback;
import tn.esprit.cityfix.engagement.exception.ApiException;
import tn.esprit.cityfix.engagement.repository.CompletedInterventionRepository;
import tn.esprit.cityfix.engagement.repository.FeedbackRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final FeedbackRepository feedbacks;
    private final CompletedInterventionRepository completed;
    private final ReportClient reports;

    /** Réaction à InterventionCompleted (RabbitMQ) : la notation est ouverte pour ce signalement. */
    @Transactional
    public void openRating(String reportId, String interventionId) {
        completed.save(new CompletedIntervention(reportId, interventionId));
        log.info("Notation ouverte pour le signalement {} (intervention {})", reportId, interventionId);
    }

    @Transactional
    public Feedback add(FeedbackDtos.Request request, CurrentUser user) {
        String reportId = request.reportId();
        ReportDto report = reports.getReport(reportId);
        CompletedIntervention intervention = completed.findById(reportId).orElse(null);
        // L'événement peut arriver un peu après le changement de statut : l'un des deux suffit
        if (intervention == null && !report.resolved()) {
            throw ApiException.unprocessable("L'intervention n'est pas terminée : la note n'est pas encore possible.");
        }
        if (feedbacks.existsByReportIdAndCitizenId(reportId, user.id())) {
            throw alreadyRated();
        }
        try {
            return feedbacks.saveAndFlush(new Feedback(reportId,
                    intervention == null ? null : intervention.getInterventionId(),
                    user.id(), report.departmentCode(), request.rating(), request.comment()));
        } catch (DataIntegrityViolationException e) {
            throw alreadyRated();
        }
    }

    @Transactional(readOnly = true)
    public Feedback get(Long id) {
        return feedbacks.findById(id).orElseThrow(() -> ApiException.notFound("Note introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Feedback> findByReport(String reportId) {
        return feedbacks.findByReportIdOrderByCreatedAtDesc(reportId);
    }

    /** @param dept code du département, ou null pour toute la ville */
    @Transactional(readOnly = true)
    public FeedbackDtos.Stats stats(String dept) {
        return dept == null || dept.isBlank()
                ? FeedbackDtos.Stats.of(null, feedbacks.statsOverall())
                : FeedbackDtos.Stats.of(dept, feedbacks.statsByDepartment(dept));
    }

    @Transactional
    public Feedback edit(Long id, FeedbackDtos.Update request, CurrentUser user) {
        Feedback feedback = get(id);
        user.requireOwner(feedback.getCitizenId());
        feedback.edit(request.rating(), request.comment());
        return feedback;
    }

    @Transactional
    public void delete(Long id, CurrentUser user) {
        Feedback feedback = get(id);
        user.requireOwnerOrAdmin(feedback.getCitizenId());
        feedbacks.delete(feedback);
    }

    private static ApiException alreadyRated() {
        return ApiException.conflict("Vous avez déjà noté ce signalement.");
    }
}
