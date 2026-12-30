package tn.esprit.cityfix.engagement.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.config.EngagementProperties;
import tn.esprit.cityfix.engagement.dto.EngagementSummary;
import tn.esprit.cityfix.engagement.repository.CommentRepository;
import tn.esprit.cityfix.engagement.repository.FeedbackRepository;
import tn.esprit.cityfix.engagement.repository.PriorityBoostRepository;
import tn.esprit.cityfix.engagement.repository.VoteRepository;

@Service
@RequiredArgsConstructor
public class EngagementService {

    private final VoteRepository votes;
    private final CommentRepository comments;
    private final FeedbackRepository feedbacks;
    private final PriorityBoostRepository boosts;
    private final EngagementProperties properties;

    /** N'appelle pas Signalement : la page reste consultable même si ce service est arrêté. */
    @Transactional(readOnly = true)
    public EngagementSummary summary(String reportId, CurrentUser user) {
        FeedbackRepository.Stats stats = feedbacks.statsByReport(reportId);
        return new EngagementSummary(reportId, votes.countByReportId(reportId),
                votes.existsByReportIdAndCitizenId(reportId, user.id()), comments.countByReportId(reportId),
                stats.getCount(), stats.getAverage(), properties.getPriorityThreshold(),
                boosts.existsById(reportId));
    }
}
