package tn.esprit.cityfix.department.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.cityfix.department.entity.Agent;
import tn.esprit.cityfix.department.entity.DepartmentCode;

import java.util.List;
import java.util.Optional;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    @EntityGraph(attributePaths = {"department", "zone"})
    List<Agent> findAllByOrderByFullNameAsc();

    @EntityGraph(attributePaths = {"department", "zone"})
    Optional<Agent> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"department", "zone"})
    List<Agent> findByDepartmentCodeOrderByFullNameAsc(DepartmentCode code);

    /**
     * Agents disponibles d'un département, éventuellement limités à une zone.
     * Les moins chargés d'abord : le premier de la liste est celui à affecter.
     */
    @EntityGraph(attributePaths = {"department", "zone"})
    @Query("""
            select a from Agent a
            left join a.zone z
            where a.available = true
              and a.department.code = :code
              and (:zoneId is null or z.id = :zoneId)
            order by a.activeJobs asc, a.fullName asc
            """)
    List<Agent> findAvailable(@Param("code") DepartmentCode code, @Param("zoneId") Long zoneId);

    boolean existsByKeycloakId(String keycloakId);

    Optional<Agent> findByKeycloakId(String keycloakId);

    boolean existsByDepartmentId(Long departmentId);

    boolean existsByZoneId(Long zoneId);
}
