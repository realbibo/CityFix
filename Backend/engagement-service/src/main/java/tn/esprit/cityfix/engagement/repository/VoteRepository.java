package tn.esprit.cityfix.engagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.engagement.entity.Vote;

import java.util.List;
import java.util.Optional;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    boolean existsByReportIdAndCitizenId(String reportId, String citizenId);

    Optional<Vote> findByReportIdAndCitizenId(String reportId, String citizenId);

    List<Vote> findByReportIdOrderByCreatedAtDesc(String reportId);

    long countByReportId(String reportId);
}
