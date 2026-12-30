
package tn.esprit.cityfix.engagement.controller;

import tn.esprit.cityfix.engagement.entity.Comment;
import tn.esprit.cityfix.engagement.service.CommentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    // Request body for creating a comment
    public record CommentRequest(
            Long reportId,
            Long citizenId,
            String content
    ) {}

    // Add a comment
    @PostMapping
    public ResponseEntity<Comment> addComment(
            @RequestBody CommentRequest request) {

        Comment comment = commentService.addComment(
                request.reportId(),
                request.citizenId(),
                request.content()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    // Get comments for a report
    @GetMapping("/reports/{reportId}")
    public ResponseEntity<List<Comment>> getCommentsByReport(
            @PathVariable Long reportId) {

        return ResponseEntity.ok(
                commentService.getCommentsByReport(reportId)
        );
    }

    // Get comments written by a citizen
    @GetMapping("/citizens/{citizenId}")
    public ResponseEntity<List<Comment>> getCommentsByCitizen(
            @PathVariable Long citizenId) {

        return ResponseEntity.ok(
                commentService.getCommentsByCitizen(citizenId)
        );
    }
}
