package tn.esprit.cityfix.department.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.department.dto.AgentDtos.AgentResponse;
import tn.esprit.cityfix.department.dto.AgentDtos.AvailabilityRequest;
import tn.esprit.cityfix.department.dto.AgentDtos.CreateAgentRequest;
import tn.esprit.cityfix.department.service.AgentService;

import java.util.List;

@RestController
@RequestMapping("/api/agents")
@Tag(name = "Agents", description = "Agents terrain, disponibilité et charge")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @Operation(summary = "Lister tous les agents")
    @GetMapping
    public List<AgentResponse> findAll() {
        return agentService.findAll();
    }

    @Operation(summary = "Agents disponibles d'un département, les moins chargés d'abord (200 · 404)",
            description = "Utilisé par le service Intervention (OpenFeign) pour choisir l'agent à affecter.")
    @GetMapping("/available")
    public List<AgentResponse> available(
            @Parameter(description = "Code du département", example = "ROADS") @RequestParam String dept,
            @Parameter(description = "Id de la zone (facultatif)", example = "1") @RequestParam(required = false) Long zone) {
        return agentService.findAvailable(dept, zone);
    }

    @Operation(summary = "Détail d'un agent (200 · 404)")
    @GetMapping("/{id}")
    public AgentResponse findById(@PathVariable Long id) {
        return agentService.findById(id);
    }

    @Operation(summary = "Créer un agent (201 · 400 · 409)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgentResponse create(@Valid @RequestBody CreateAgentRequest request) {
        return agentService.create(request);
    }

    @Operation(summary = "Changer la disponibilité d'un agent (200 · 400 · 404)")
    @PatchMapping("/{id}/availability")
    public AgentResponse updateAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return agentService.updateAvailability(id, request.available());
    }
}
