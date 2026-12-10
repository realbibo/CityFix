package tn.esprit.cityfix.engagement.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "engagement-service", description = "Endpoint de vérification")
public class HelloController {

    @Operation(summary = "Vérifier que le service Engagement citoyen fonctionne")
    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of(
                "service", "engagement-service",
                "status", "UP",
                "message", "Hello from Service Engagement citoyen!",
                "time", Instant.now().toString());
    }
}
