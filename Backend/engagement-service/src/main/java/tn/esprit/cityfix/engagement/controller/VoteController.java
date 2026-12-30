package tn.esprit.cityfix.engagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.dto.VoteDtos;
import tn.esprit.cityfix.engagement.service.VoteService;

import java.util.List;

@RestController
@RequestMapping("/api/votes")
@RequiredArgsConstructor
@Tag(name = "Votes", description = "Un vote par citoyen et par signalement ; au seuil, la priorité est relevée")
public class VoteController {

    private final VoteService votes;

    @Operation(summary = "Voter pour un signalement",
            description = "Vérifie le signalement auprès de report-service (OpenFeign). "
                    + "Au seuil de votes, publie PriorityBoosted (RabbitMQ).")
    @ApiErrors.Create
    @ApiErrors.Conflict
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VoteDtos.Response vote(@Valid @RequestBody VoteDtos.Request request, CurrentUser user) {
        return VoteDtos.Response.from(votes.vote(request.reportId(), user));
    }

    @Operation(summary = "Retirer mon vote")
    @ApiErrors.Delete
    @DeleteMapping("/{reportId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@PathVariable String reportId, CurrentUser user) {
        votes.withdraw(reportId, user);
    }

    @Operation(summary = "Votes d'un signalement")
    @ApiErrors.Read
    @GetMapping("/reports/{reportId}")
    public List<VoteDtos.Response> byReport(@PathVariable String reportId) {
        return votes.findByReport(reportId).stream().map(VoteDtos.Response::from).toList();
    }
}
