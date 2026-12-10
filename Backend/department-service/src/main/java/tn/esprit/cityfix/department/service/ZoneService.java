package tn.esprit.cityfix.department.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.department.dto.ZoneDtos.CreateZoneRequest;
import tn.esprit.cityfix.department.dto.ZoneDtos.ZoneResponse;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.Zone;
import tn.esprit.cityfix.department.exception.ApiException;
import tn.esprit.cityfix.department.repository.AgentRepository;
import tn.esprit.cityfix.department.repository.ZoneRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ZoneService {

    private final ZoneRepository zones;
    private final AgentRepository agents;
    private final DepartmentService departmentService;

    public ZoneService(ZoneRepository zones, AgentRepository agents, DepartmentService departmentService) {
        this.zones = zones;
        this.agents = agents;
        this.departmentService = departmentService;
    }

    public List<ZoneResponse> findAll() {
        return zones.findAllByOrderByNameAsc().stream().map(ZoneResponse::from).toList();
    }

    public List<ZoneResponse> findByDepartment(String code) {
        Department d = departmentService.require(code);
        return zones.findByDepartmentCodeOrderByNameAsc(d.getCode()).stream().map(ZoneResponse::from).toList();
    }

    @Transactional
    public ZoneResponse create(CreateZoneRequest req) {
        Department d = departmentService.requireReference(req.departmentCode());
        String name = req.name().trim();
        if (zones.existsByNameAndDepartmentId(name, d.getId())) {
            throw ApiException.conflict("La zone « " + name + " » existe déjà pour " + d.getCode());
        }
        return ZoneResponse.from(zones.save(new Zone(name, req.district(), d)));
    }

    @Transactional
    public void delete(Long id) {
        Zone z = zones.findById(id).orElseThrow(() -> ApiException.notFound("Zone introuvable : " + id));
        if (agents.existsByZoneId(id)) {
            throw ApiException.conflict("Des agents sont encore rattachés à cette zone");
        }
        zones.delete(z);
    }
}
