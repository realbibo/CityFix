package tn.esprit.cityfix.engagement.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.engagement.client.ReportClient;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.entity.Comment;
import tn.esprit.cityfix.engagement.exception.ApiException;
import tn.esprit.cityfix.engagement.repository.CommentRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository comments;
    private final ReportClient reports;

    @Transactional
    public Comment add(String reportId, String content, CurrentUser user) {
        reports.getReport(reportId);   // 404 si le signalement n'existe pas, 503 si Signalement est arrêté
        return comments.save(new Comment(reportId, user.id(), user.name(), content));
    }

    @Transactional(readOnly = true)
    public Comment get(Long id) {
        return comments.findById(id).orElseThrow(() -> ApiException.notFound("Commentaire introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<Comment> findByReport(String reportId) {
        return comments.findByReportIdOrderByCreatedAtDesc(reportId);
    }

    @Transactional(readOnly = true)
    public List<Comment> findMine(CurrentUser user) {
        return comments.findByCitizenIdOrderByCreatedAtDesc(user.id());
    }

    @Transactional
    public Comment edit(Long id, String content, CurrentUser user) {
        Comment comment = get(id);
        user.requireOwner(comment.getCitizenId());
        comment.edit(content);
        return comment;
    }

    @Transactional
    public void delete(Long id, CurrentUser user) {
        Comment comment = get(id);
        user.requireOwnerOrAdmin(comment.getCitizenId());
        comments.delete(comment);
    }
}
