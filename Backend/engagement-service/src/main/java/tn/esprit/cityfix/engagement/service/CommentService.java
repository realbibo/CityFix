
package tn.esprit.cityfix.engagement.service;

import tn.esprit.cityfix.engagement.entity.Comment;
import tn.esprit.cityfix.engagement.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommentService {

    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Transactional
    public Comment addComment(Long reportId, Long citizenId, String content) {

        if (reportId == null || citizenId == null) {
            throw new IllegalArgumentException(
                    "Report ID and citizen ID are required."
            );
        }

        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "Comment content cannot be empty."
            );
        }

        if (content.length() > 2000) {
            throw new IllegalArgumentException(
                    "Comment cannot exceed 2000 characters."
            );
        }

        Comment comment = new Comment();
        comment.setReportId(reportId);
        comment.setCitizenId(citizenId);
        comment.setContent(content.trim());

        return commentRepository.save(comment);
    }

    public List<Comment> getCommentsByReport(Long reportId) {
        return commentRepository.findByReportIdOrderByCreatedAtDesc(reportId);
    }

    public List<Comment> getCommentsByCitizen(Long citizenId) {
        return commentRepository.findByCitizenId(citizenId);
    }
}
