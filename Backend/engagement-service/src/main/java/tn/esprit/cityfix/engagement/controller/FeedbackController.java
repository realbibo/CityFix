package tn.esprit.cityfix.engagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.dto.FeedbackDtos;
import tn.esprit.cityfix.engagement.service.FeedbackService;

import java.util.List;

@RestController
@RequestMapping("/api/feedbacks")
@RequiredArgsConstructor
@Tag(name = "Notes de satisfaction", description = "Une note par citoyen, une fois l'intervention terminée")
public class FeedbackController {

    private final FeedbackService feedbacks;

    @Operation(summary = "Noter la réparation",
            description = "Possible après réception d'InterventionCompleted (RabbitMQ) ou si le signalement est RESOLVED.")
    @ApiErrors.Create
    @ApiErrors.Conflict
    @ApiErrors.Unprocessable
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FeedbackDtos.Response add(@Valid @RequestBody FeedbackDtos.Request request, CurrentUser user) {
        return FeedbackDtos.Response.from(feedbacks.add(request, user));
    }

    @Operation(summary = "Notes d'un signalement")
    @ApiErrors.Read
    @GetMapping("/reports/{reportId}")
    public List<FeedbackDtos.Response> byReport(@PathVariable String reportId) {
        return feedbacks.findByReport(reportId).stream().map(FeedbackDtos.Response::from).toList();
    }

    @Operation(summary = "Satisfaction moyenne", description = "Par département, ou toute la ville sans paramètre.")
    @ApiErrors.Read
    @GetMapping("/stats")
    public FeedbackDtos.Stats stats(
            @Parameter(description = "Code du département", example = "LIGHTING")
            @RequestParam(required = false) String dept) {
        return feedbacks.stats(dept);
    }

    @Operation(summary = "Détail d'une note")
    @ApiErrors.Read
    @ApiErrors.NotFound
    @GetMapping("/{id}")
    public FeedbackDtos.Response get(@PathVariable Long id) {
        return FeedbackDtos.Response.from(feedbacks.get(id));
    }

    @Operation(summary = "Modifier ma note")
    @ApiErrors.Update
    @PutMapping("/{id}")
    public FeedbackDtos.Response edit(@PathVariable Long id, @Valid @RequestBody FeedbackDtos.Update request,
                                      CurrentUser user) {
        return FeedbackDtos.Response.from(feedbacks.edit(id, request, user));
    }

    @Operation(summary = "Supprimer une note", description = "L'auteur, ou un ADMIN.")
    @ApiErrors.Delete
    @ApiErrors.Forbidden
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, CurrentUser user) {
        feedbacks.delete(id, user);
    }
}
