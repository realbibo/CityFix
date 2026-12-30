
package tn.esprit.cityfix.engagement.service;

import tn.esprit.cityfix.engagement.entity.Feedback;
import tn.esprit.cityfix.engagement.exception.DuplicateVoteException;
import tn.esprit.cityfix.engagement.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;

    public FeedbackService(FeedbackRepository feedbackRepository) {
        this.feedbackRepository = feedbackRepository;
    }

    @Transactional
    public Feedback addFeedback(
            Long interventionId,
            Long citizenId,
            Integer rating,
            String comment,
            boolean interventionCompleted) {

        if (interventionId == null || citizenId == null) {
            throw new IllegalArgumentException(
                    "Intervention ID and citizen ID are required."
            );
        }

        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "Rating must be between 1 and 5."
            );
        }

        if (!interventionCompleted) {
            throw new IllegalStateException(
                    "Feedback can only be submitted after intervention completion."
            );
        }

        if (feedbackRepository.existsByInterventionIdAndCitizenId(
                interventionId, citizenId)) {
            throw new DuplicateVoteException(
                    "This citizen has already submitted feedback for this intervention."
            );
        }

        Feedback feedback = new Feedback();
        feedback.setInterventionId(interventionId);
        feedback.setCitizenId(citizenId);
        feedback.setRating(rating);
        feedback.setComment(
                comment == null || comment.isBlank() ? null : comment.trim()
        );

        return feedbackRepository.save(feedback);
    }

    public List<Feedback> getFeedbackByIntervention(Long interventionId) {
        return feedbackRepository.findByInterventionId(interventionId);
    }

    public double getAverageRating(Long interventionId) {

        List<Feedback> feedbacks =
                feedbackRepository.findByInterventionId(interventionId);

        if (feedbacks.isEmpty()) {
            return 0.0;
        }

        return feedbacks.stream()
                .mapToInt(Feedback::getRating)
                .average()
                .orElse(0.0);
    }
}
