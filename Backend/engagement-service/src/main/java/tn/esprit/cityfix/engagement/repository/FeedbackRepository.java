
package tn.esprit.cityfix.engagement.repository;

import tn.esprit.cityfix.engagement.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByInterventionIdAndCitizenId(
            Long interventionId,
            Long citizenId
    );

    List<Feedback> findByInterventionId(Long interventionId);

    boolean existsByInterventionIdAndCitizenId(
            Long interventionId,
            Long citizenId
    );
}
