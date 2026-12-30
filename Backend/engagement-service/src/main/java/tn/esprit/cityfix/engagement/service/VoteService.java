package tn.esprit.cityfix.engagement.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.engagement.client.ReportClient;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.config.EngagementProperties;
import tn.esprit.cityfix.engagement.entity.Vote;
import tn.esprit.cityfix.engagement.exception.ApiException;
import tn.esprit.cityfix.engagement.repository.PriorityBoostRepository;
import tn.esprit.cityfix.engagement.repository.VoteRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class VoteService {

    private final VoteRepository votes;
    private final PriorityBoostRepository boosts;
    private final ReportClient reports;
    private final EngagementProperties properties;

    @Transactional
    public Vote vote(String reportId, CurrentUser user) {
        if (reports.getReport(reportId).closed()) {
            throw ApiException.conflict("Ce signalement est clos : le vote n'est plus possible.");
        }
        if (votes.existsByReportIdAndCitizenId(reportId, user.id())) {
            throw alreadyVoted();
        }
        Vote saved;
        try {
            saved = votes.saveAndFlush(new Vote(reportId, user.id()));
        } catch (DataIntegrityViolationException e) {
            // Double clic : les deux requêtes ont passé le test ci-dessus, la contrainte UNIQUE tranche
            throw alreadyVoted();
        }
        long total = votes.countByReportId(reportId);
        if (total >= properties.getPriorityThreshold() && boosts.insertIfAbsent(reportId, total) == 1) {
            log.info("Signalement {} : {} votes, priorité à relever", reportId, total);
        }
        return saved;
    }

    @Transactional
    public void withdraw(String reportId, CurrentUser user) {
        Vote vote = votes.findByReportIdAndCitizenId(reportId, user.id())
                .orElseThrow(() -> ApiException.notFound("Vous n'avez pas voté pour ce signalement."));
        votes.delete(vote);
    }

    @Transactional(readOnly = true)
    public List<Vote> findByReport(String reportId) {
        return votes.findByReportIdOrderByCreatedAtDesc(reportId);
    }

    private static ApiException alreadyVoted() {
        return ApiException.conflict("Vous avez déjà voté pour ce signalement.");
    }
}
