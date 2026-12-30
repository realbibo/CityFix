package tn.esprit.cityfix.engagement.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.engagement.config.CurrentUser;
import tn.esprit.cityfix.engagement.config.EngagementProperties;
import tn.esprit.cityfix.engagement.dto.EngagementSummary;
import tn.esprit.cityfix.engagement.service.EngagementService;

import java.util.Map;

@RestController
@RequestMapping("/api/engagement")
@RequiredArgsConstructor
@Tag(name = "Engagement", description = "Résumé par signalement et configuration centralisée")
public class EngagementController {

    private final EngagementService engagement;
    private final EngagementProperties properties;

    @Operation(summary = "Résumé d'un signalement", description = "Votes, commentaires, note moyenne et priorité.")
    @ApiErrors.Read
    @GetMapping("/{reportId}")
    public EngagementSummary summary(@PathVariable String reportId, CurrentUser user) {
        return engagement.summary(reportId, user);
    }

    @Operation(summary = "Configuration reçue du Config Server",
            description = "Change sans redémarrage après POST /actuator/refresh.")
    @ApiErrors.Read
    @GetMapping("/welcome")
    public Map<String, Object> welcome() {
        return Map.of("message", properties.getWelcomeMessage(),
                "priorityThreshold", properties.getPriorityThreshold());
    }
}
