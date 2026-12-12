package tn.esprit.cityfix.department.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.department.entity.InterventionAssignment;

public interface InterventionAssignmentRepository extends JpaRepository<InterventionAssignment, String> {

    boolean existsByAgentId(Long agentId);
}
