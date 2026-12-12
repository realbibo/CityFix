package tn.esprit.cityfix.department.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.department.dto.DepartmentDtos.CreateDepartmentRequest;
import tn.esprit.cityfix.department.dto.DepartmentDtos.DepartmentResponse;
import tn.esprit.cityfix.department.dto.DepartmentDtos.UpdateDepartmentRequest;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.DepartmentCode;
import tn.esprit.cityfix.department.exception.ApiException;
import tn.esprit.cityfix.department.repository.AgentRepository;
import tn.esprit.cityfix.department.repository.DepartmentRepository;
import tn.esprit.cityfix.department.repository.ZoneRepository;

import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departments;
    private final ZoneRepository zones;
    private final AgentRepository agents;

    public DepartmentService(DepartmentRepository departments, ZoneRepository zones, AgentRepository agents) {
        this.departments = departments;
        this.zones = zones;
        this.agents = agents;
    }

    public List<DepartmentResponse> findAll() {
        return departments.findAll().stream()
                .sorted(Comparator.comparing(Department::getCode))
                .map(DepartmentResponse::from)
                .toList();
    }

    public DepartmentResponse findByCode(String code) {
        return DepartmentResponse.from(require(code));
    }

    @Transactional
    public DepartmentResponse create(CreateDepartmentRequest req) {
        if (departments.existsByCode(req.code())) {
            throw ApiException.conflict("Le département " + req.code() + " existe déjà");
        }
        Department saved = departments.save(new Department(req.code(), req.name().trim(), req.email(), req.phone()));
        return DepartmentResponse.from(saved);
    }

    @Transactional
    public DepartmentResponse update(String code, UpdateDepartmentRequest req) {
        Department d = require(code);
        d.setName(req.name().trim());
        d.setEmail(req.email());
        d.setPhone(req.phone());
        return DepartmentResponse.from(d);
    }

    @Transactional
    public void delete(String code) {
        Department d = require(code);
        if (zones.existsByDepartmentId(d.getId()) || agents.existsByDepartmentId(d.getId())) {
            throw ApiException.conflict("Le département " + d.getCode() + " a encore des zones ou des agents");
        }
        departments.delete(d);
    }

    /** Département existant ou 404 (code inconnu ou absent de la base). */
    Department require(String code) {
        return DepartmentCode.parse(code)
                .flatMap(departments::findByCode)
                .orElseThrow(() -> ApiException.notFound("Département introuvable : " + code));
    }

    /** Pareil, mais pour une référence dans un corps de requête : 400 au lieu de 404. */
    Department requireReference(String code) {
        return DepartmentCode.parse(code)
                .flatMap(departments::findByCode)
                .orElseThrow(() -> ApiException.badRequest("Département inconnu : " + code));
    }
}
