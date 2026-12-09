
package com.cityfix.engagement.service;

import com.cityfix.engagement.entity.Vote;
import com.cityfix.engagement.exception.DuplicateVoteException;
import com.cityfix.engagement.repository.VoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VoteService {

    private static final long PRIORITY_THRESHOLD = 10;

    private final VoteRepository voteRepository;

    public VoteService(VoteRepository voteRepository) {
        this.voteRepository = voteRepository;
    }

    @Transactional
    public Vote addVote(Long reportId, Long citizenId) {

        if (reportId == null || citizenId == null) {
            throw new IllegalArgumentException(
                    "Report ID and citizen ID are required."
            );
        }

        if (voteRepository.existsByReportIdAndCitizenId(
                reportId, citizenId)) {
            throw new DuplicateVoteException(
                    "This citizen has already voted for this report."
            );
        }

        Vote vote = new Vote();
        vote.setReportId(reportId);
        vote.setCitizenId(citizenId);

        Vote savedVote = voteRepository.save(vote);

        long totalVotes = voteRepository.countByReportId(reportId);

        if (totalVotes == PRIORITY_THRESHOLD) {
            System.out.println(
                    "Report " + reportId +
                            " has reached 10 votes and should be prioritized."
            );
        }

        return savedVote;
    }

    public long countVotes(Long reportId) {
        return voteRepository.countByReportId(reportId);
    }

    public List<Vote> getVotesByReport(Long reportId) {
        return voteRepository.findByReportId(reportId);
    }
}
