package tn.esprit.cityfix.engagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.dto.CommentDtos;
import tn.esprit.cityfix.engagement.service.CommentService;

import java.util.List;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
@Tag(name = "Commentaires", description = "Seul l'auteur modifie ; l'auteur ou un ADMIN supprime")
public class CommentController {

    private final CommentService comments;

    @Operation(summary = "Commenter un signalement")
    @ApiErrors.Create
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDtos.Response add(@Valid @RequestBody CommentDtos.Request request, CurrentUser user) {
        return CommentDtos.Response.from(comments.add(request.reportId(), request.content(), user));
    }

    @Operation(summary = "Commentaires d'un signalement", description = "Du plus récent au plus ancien.")
    @ApiErrors.Read
    @GetMapping("/reports/{reportId}")
    public List<CommentDtos.Response> byReport(@PathVariable String reportId) {
        return comments.findByReport(reportId).stream().map(CommentDtos.Response::from).toList();
    }

    @Operation(summary = "Mes commentaires")
    @ApiErrors.Read
    @GetMapping("/me")
    public List<CommentDtos.Response> mine(CurrentUser user) {
        return comments.findMine(user).stream().map(CommentDtos.Response::from).toList();
    }

    @Operation(summary = "Détail d'un commentaire")
    @ApiErrors.Read
    @ApiErrors.NotFound
    @GetMapping("/{id}")
    public CommentDtos.Response get(@PathVariable Long id) {
        return CommentDtos.Response.from(comments.get(id));
    }

    @Operation(summary = "Modifier mon commentaire")
    @ApiErrors.Update
    @PutMapping("/{id}")
    public CommentDtos.Response edit(@PathVariable Long id, @Valid @RequestBody CommentDtos.Update request,
                                     CurrentUser user) {
        return CommentDtos.Response.from(comments.edit(id, request.content(), user));
    }

    @Operation(summary = "Supprimer un commentaire", description = "L'auteur, ou un ADMIN (modération).")
    @ApiErrors.Delete
    @ApiErrors.Forbidden
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, CurrentUser user) {
        comments.delete(id, user);
    }
}
