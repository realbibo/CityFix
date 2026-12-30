package tn.esprit.cityfix.engagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.engagement.entity.CompletedIntervention;

public interface CompletedInterventionRepository extends JpaRepository<CompletedIntervention, String> {
}
