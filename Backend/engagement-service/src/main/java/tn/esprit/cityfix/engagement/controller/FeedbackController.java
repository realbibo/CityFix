
package tn.esprit.cityfix.engagement.controller;

import tn.esprit.cityfix.engagement.entity.Feedback;
import tn.esprit.cityfix.engagement.service.FeedbackService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    // Request body for submitting feedback
    public record FeedbackRequest(
            Long interventionId,
            Long citizenId,
            Integer rating,
            String comment,
            boolean interventionCompleted
    ) {}

    // Submit feedback
    @PostMapping
    public ResponseEntity<Feedback> addFeedback(
            @RequestBody FeedbackRequest request) {

        Feedback feedback = feedbackService.addFeedback(
                request.interventionId(),
                request.citizenId(),
                request.rating(),
                request.comment(),
                request.interventionCompleted()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(feedback);
    }

    // Get feedback for an intervention
    @GetMapping("/interventions/{interventionId}")
    public ResponseEntity<List<Feedback>> getFeedbackByIntervention(
            @PathVariable Long interventionId) {

        return ResponseEntity.ok(
                feedbackService.getFeedbackByIntervention(interventionId)
        );
    }

    // Get average rating for an intervention
    @GetMapping("/interventions/{interventionId}/average")
    public ResponseEntity<Double> getAverageRating(
            @PathVariable Long interventionId) {

        return ResponseEntity.ok(
                feedbackService.getAverageRating(interventionId)
        );
    }
}
