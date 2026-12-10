package tn.esprit.cityfix.department.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.department.dto.AgentDtos.AgentResponse;
import tn.esprit.cityfix.department.dto.AgentDtos.CreateAgentRequest;
import tn.esprit.cityfix.department.entity.Agent;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.Zone;
import tn.esprit.cityfix.department.exception.ApiException;
import tn.esprit.cityfix.department.messaging.InterventionStatusChangedEvent;
import tn.esprit.cityfix.department.repository.AgentRepository;
import tn.esprit.cityfix.department.repository.ZoneRepository;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class AgentService {

    private static final Logger log = LoggerFactory.getLogger(AgentService.class);

    /** Statuts d'intervention qui occupent un agent. */
    private static final Set<String> ACTIVE_STATUSES = Set.of("ASSIGNED", "IN_PROGRESS");

    private final AgentRepository agents;
    private final ZoneRepository zones;
    private final DepartmentService departmentService;

    public AgentService(AgentRepository agents, ZoneRepository zones, DepartmentService departmentService) {
        this.agents = agents;
        this.zones = zones;
        this.departmentService = departmentService;
    }

    public List<AgentResponse> findAll() {
        return agents.findAllByOrderByFullNameAsc().stream().map(AgentResponse::from).toList();
    }

    public AgentResponse findById(Long id) {
        return AgentResponse.from(require(id));
    }

    public List<AgentResponse> findByDepartment(String code) {
        Department d = departmentService.require(code);
        return agents.findByDepartmentCodeOrderByFullNameAsc(d.getCode()).stream().map(AgentResponse::from).toList();
    }

    /** Agents disponibles, les moins chargés d'abord (appelé par Intervention via OpenFeign). */
    public List<AgentResponse> findAvailable(String code, Long zoneId) {
        Department d = departmentService.require(code);
        return agents.findAvailable(d.getCode(), zoneId).stream().map(AgentResponse::from).toList();
    }

    @Transactional
    public AgentResponse create(CreateAgentRequest req) {
        Department d = departmentService.requireReference(req.departmentCode());
        Zone zone = null;
        if (req.zoneId() != null) {
            zone = zones.findById(req.zoneId())
                    .orElseThrow(() -> ApiException.badRequest("Zone inconnue : " + req.zoneId()));
            if (!Objects.equals(zone.getDepartment().getId(), d.getId())) {
                throw ApiException.badRequest("La zone " + req.zoneId() + " n'appartient pas au département " + d.getCode());
            }
        }
        String keycloakId = req.keycloakId().trim();
        if (agents.existsByKeycloakId(keycloakId)) {
            throw ApiException.conflict("Un agent existe déjà pour ce compte Keycloak");
        }
        return AgentResponse.from(agents.save(new Agent(keycloakId, req.fullName().trim(), d, zone)));
    }

    @Transactional
    public AgentResponse updateAvailability(Long id, boolean available) {
        Agent a = require(id);
        a.setAvailable(available);
        return AgentResponse.from(a);
    }

    /**
     * Met à jour la charge d'un agent quand une intervention change de statut.
     * +1 quand elle devient active (ASSIGNED / IN_PROGRESS), -1 quand elle cesse de l'être (DONE, annulée…).
     */
    @Transactional
    public void applyInterventionStatus(InterventionStatusChangedEvent event) {
        if (event.agentId() == null) {
            return;
        }
        boolean wasActive = isActive(event.previousStatus());
        boolean isActive = isActive(event.newStatus());
        if (wasActive == isActive) {
            return;
        }
        agents.findById(event.agentId()).ifPresentOrElse(agent -> {
            if (isActive) {
                agent.incrementActiveJobs();
            } else {
                agent.decrementActiveJobs();
            }
            log.info("Agent {} : activeJobs = {} (intervention {} : {} → {})", agent.getId(), agent.getActiveJobs(),
                    event.interventionId(), event.previousStatus(), event.newStatus());
        }, () -> log.warn("InterventionStatusChanged pour un agent inconnu : {}", event.agentId()));
    }

    private static boolean isActive(String status) {
        return status != null && ACTIVE_STATUSES.contains(status.toUpperCase(Locale.ROOT));
    }

    private Agent require(Long id) {
        return agents.findWithDetailsById(id).orElseThrow(() -> ApiException.notFound("Agent introuvable : " + id));
    }
}
