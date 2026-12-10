package tn.esprit.cityfix.department.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "department-service", description = "Endpoint de vérification")
public class HelloController {

    @Operation(summary = "Vérifier que le service Département & Agent fonctionne")
    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of(
                "service", "department-service",
                "status", "UP",
                "message", "Hello from Service Département & Agent!",
                "time", Instant.now().toString());
    }
}
