
package com.cityfix.engagement.repository;

import com.cityfix.engagement.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByReportIdOrderByCreatedAtDesc(Long reportId);

    List<Comment> findByCitizenId(Long citizenId);
}
