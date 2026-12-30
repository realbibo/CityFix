
package tn.esprit.cityfix.engagement.repository;

import tn.esprit.cityfix.engagement.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    boolean existsByReportIdAndCitizenId(Long reportId, Long citizenId);

    List<Vote> findByReportId(Long reportId);

    long countByReportId(Long reportId);
}
