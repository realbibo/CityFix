package tn.esprit.cityfix.department.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.department.dto.AgentDtos.AgentResponse;
import tn.esprit.cityfix.department.dto.DepartmentDtos.CreateDepartmentRequest;
import tn.esprit.cityfix.department.dto.DepartmentDtos.DepartmentResponse;
import tn.esprit.cityfix.department.dto.DepartmentDtos.UpdateDepartmentRequest;
import tn.esprit.cityfix.department.dto.ZoneDtos.ZoneResponse;
import tn.esprit.cityfix.department.service.AgentService;
import tn.esprit.cityfix.department.service.DepartmentService;
import tn.esprit.cityfix.department.service.ZoneService;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Départements", description = "Départements municipaux : ROADS, LIGHTING, WASTE, WATER, GREEN")
public class DepartmentController {

    private final DepartmentService departmentService;
    private final ZoneService zoneService;
    private final AgentService agentService;

    public DepartmentController(DepartmentService departmentService, ZoneService zoneService, AgentService agentService) {
        this.departmentService = departmentService;
        this.zoneService = zoneService;
        this.agentService = agentService;
    }

    @Operation(summary = "Lister les départements")
    @GetMapping
    public List<DepartmentResponse> findAll() {
        return departmentService.findAll();
    }

    @Operation(summary = "Détail d'un département (200 · 404)")
    @GetMapping("/{code}")
    public DepartmentResponse findByCode(@PathVariable String code) {
        return departmentService.findByCode(code);
    }

    @Operation(summary = "Créer un département (201 · 400 · 409)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody CreateDepartmentRequest request) {
        return departmentService.create(request);
    }

    @Operation(summary = "Modifier un département (200 · 400 · 404)")
    @PutMapping("/{code}")
    public DepartmentResponse update(@PathVariable String code, @Valid @RequestBody UpdateDepartmentRequest request) {
        return departmentService.update(code, request);
    }

    @Operation(summary = "Supprimer un département sans zones ni agents (204 · 404 · 409)")
    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code) {
        departmentService.delete(code);
    }

    @Operation(summary = "Agents d'un département (200 · 404)")
    @GetMapping("/{code}/agents")
    public List<AgentResponse> agents(@PathVariable String code) {
        return agentService.findByDepartment(code);
    }

    @Operation(summary = "Zones d'un département (200 · 404)")
    @GetMapping("/{code}/zones")
    public List<ZoneResponse> zones(@PathVariable String code) {
        return zoneService.findByDepartment(code);
    }
}
