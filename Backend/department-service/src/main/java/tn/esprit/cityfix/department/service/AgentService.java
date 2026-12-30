package tn.esprit.cityfix.department.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.department.dto.AgentDtos.AgentResponse;
import tn.esprit.cityfix.department.dto.AgentDtos.CreateAgentRequest;
import tn.esprit.cityfix.department.entity.Agent;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.InterventionAssignment;
import tn.esprit.cityfix.department.entity.Zone;
import tn.esprit.cityfix.department.exception.ApiException;
import tn.esprit.cityfix.department.messaging.InterventionStatusChangedEvent;
import tn.esprit.cityfix.department.repository.AgentRepository;
import tn.esprit.cityfix.department.repository.InterventionAssignmentRepository;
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
    private final InterventionAssignmentRepository assignments;
    private final DepartmentService departmentService;

    public AgentService(AgentRepository agents, ZoneRepository zones,
                        InterventionAssignmentRepository assignments, DepartmentService departmentService) {
        this.agents = agents;
        this.zones = zones;
        this.assignments = assignments;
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
     * Met à jour la charge des agents quand une intervention change de statut.
     * L'événement ne porte que le nouveau statut : l'intervention active et son agent sont mémorisés
     * (table intervention_assignments) pour compter chaque intervention une seule fois.
     * <ul>
     *   <li>ASSIGNED / IN_PROGRESS : +1 pour l'agent (ou transfert de l'ancien vers le nouveau agent) ;</li>
     *   <li>DONE, PLANNED ou autre : -1 pour l'agent qui la portait, s'il y en avait un.</li>
     * </ul>
     * Un même événement reçu deux fois ne change rien.
     */
    @Transactional
    public void applyInterventionStatus(InterventionStatusChangedEvent event) {
        if (event == null || event.interventionId() == null || event.status() == null) {
            log.warn("InterventionStatusChanged incomplet ignoré : {}", event);
            return;
        }
        var current = assignments.findById(event.interventionId());

        if (!isActive(event.status())) {
            current.ifPresent(a -> {
                a.getAgent().decrementActiveJobs();
                assignments.delete(a);
                logLoad(a.getAgent(), event);
            });
            return;
        }

        Agent agent = resolveAgent(event.agentId());
        if (agent == null) {
            log.warn("InterventionStatusChanged {} : agent inconnu « {} », charge inchangée",
                    event.interventionId(), event.agentId());
            return;
        }
        if (current.isEmpty()) {
            agent.incrementActiveJobs();
            assignments.save(new InterventionAssignment(event.interventionId(), agent));
            logLoad(agent, event);
        } else if (!Objects.equals(current.get().getAgent().getId(), agent.getId())) {
            Agent previous = current.get().getAgent();
            previous.decrementActiveJobs();
            agent.incrementActiveJobs();
            current.get().setAgent(agent);
            logLoad(previous, event);
            logLoad(agent, event);
        }
    }

    /** agentId = id de l'agent dans ce service, ou son keycloakId. */
    private Agent resolveAgent(String agentId) {
        if (agentId == null || agentId.isBlank()) {
            return null;
        }
        String id = agentId.trim();
        if (id.chars().allMatch(Character::isDigit)) {
            try {
                return agents.findById(Long.parseLong(id)).orElse(null);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return agents.findByKeycloakId(id).orElse(null);
    }

    private static void logLoad(Agent agent, InterventionStatusChangedEvent event) {
        log.info("Agent {} : activeJobs = {} (intervention {} → {})",
                agent.getId(), agent.getActiveJobs(), event.interventionId(), event.status());
    }

    private static boolean isActive(String status) {
        return ACTIVE_STATUSES.contains(status.trim().toUpperCase(Locale.ROOT));
    }

    private Agent require(Long id) {
        return agents.findWithDetailsById(id).orElseThrow(() -> ApiException.notFound("Agent introuvable : " + id));
    }
}
