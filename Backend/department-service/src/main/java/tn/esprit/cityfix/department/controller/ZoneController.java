package tn.esprit.cityfix.department.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.department.dto.ZoneDtos.CreateZoneRequest;
import tn.esprit.cityfix.department.dto.ZoneDtos.ZoneResponse;
import tn.esprit.cityfix.department.service.ZoneService;

import java.util.List;

@RestController
@RequestMapping("/api/zones")
@Tag(name = "Zones", description = "Zones d'intervention des départements")
public class ZoneController {

    private final ZoneService zoneService;

    public ZoneController(ZoneService zoneService) {
        this.zoneService = zoneService;
    }

    @Operation(summary = "Lister toutes les zones")
    @GetMapping
    public List<ZoneResponse> findAll() {
        return zoneService.findAll();
    }

    @Operation(summary = "Créer une zone (201 · 400 · 409)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ZoneResponse create(@Valid @RequestBody CreateZoneRequest request) {
        return zoneService.create(request);
    }

    @Operation(summary = "Supprimer une zone sans agents (204 · 404 · 409)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        zoneService.delete(id);
    }
}
