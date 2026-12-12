package tn.esprit.cityfix.sla.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaPolicy;

import java.util.List;
import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, Long> {

    Optional<SlaPolicy> findByCategoryAndPriority(String category, Priority priority);

    List<SlaPolicy> findByCategory(String category);
}
