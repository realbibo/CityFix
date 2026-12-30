package tn.esprit.cityfix.engagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.engagement.entity.Comment;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByReportIdOrderByCreatedAtDesc(String reportId);

    List<Comment> findByCitizenIdOrderByCreatedAtDesc(String citizenId);

    long countByReportId(String reportId);
}
