package tn.esprit.cityfix.sla.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.sla.entity.Alert;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findByRecipientIdOrderByCreatedAtDesc(String recipientId);

    List<Alert> findByReportIdOrderByCreatedAtDesc(String reportId);
}
