
package tn.esprit.cityfix.engagement.repository;

import tn.esprit.cityfix.engagement.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByReportIdOrderByCreatedAtDesc(Long reportId);

    List<Comment> findByCitizenId(Long citizenId);
}
