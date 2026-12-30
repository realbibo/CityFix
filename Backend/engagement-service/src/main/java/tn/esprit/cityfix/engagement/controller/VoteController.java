
package tn.esprit.cityfix.engagement.controller;

import tn.esprit.cityfix.engagement.entity.Vote;
import tn.esprit.cityfix.engagement.service.VoteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/votes")
public class VoteController {

    private final VoteService voteService;

    public VoteController(VoteService voteService) {
        this.voteService = voteService;
    }

    // Request body for creating a vote
    public record VoteRequest(
            Long reportId,
            Long citizenId
    ) {}

    // Add a vote
    @PostMapping
    public ResponseEntity<Vote> addVote(
            @RequestBody VoteRequest request) {

        Vote vote = voteService.addVote(
                request.reportId(),
                request.citizenId()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(vote);
    }

    // Get all votes for a report
    @GetMapping("/reports/{reportId}")
    public ResponseEntity<List<Vote>> getVotesByReport(
            @PathVariable Long reportId) {

        return ResponseEntity.ok(
                voteService.getVotesByReport(reportId)
        );
    }

    // Count votes for a report
    @GetMapping("/reports/{reportId}/count")
    public ResponseEntity<Long> countVotes(
            @PathVariable Long reportId) {

        return ResponseEntity.ok(
                voteService.countVotes(reportId)
        );
    }
}
