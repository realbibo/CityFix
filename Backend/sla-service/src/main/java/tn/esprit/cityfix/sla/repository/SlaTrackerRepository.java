package tn.esprit.cityfix.sla.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.cityfix.sla.entity.SlaStatus;
import tn.esprit.cityfix.sla.entity.SlaTracker;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SlaTrackerRepository extends JpaRepository<SlaTracker, Long> {

    Optional<SlaTracker> findByReportId(String reportId);

    boolean existsByReportId(String reportId);

    /** Filtres optionnels du tableau de bord ; les plus urgents d'abord. */
    @Query("""
            select t from SlaTracker t
            where (:status is null or t.status = :status)
              and (:dept is null or t.departmentCode = :dept)
            order by t.deadline""")
    List<SlaTracker> search(@Param("status") SlaStatus status, @Param("dept") String dept);

    // ----- requêtes du contrôle planifié (index status + deadline) -----

    /** Seuil d'alerte dépassé, échéance pas encore atteinte → AT_RISK. */
    List<SlaTracker> findByStatusAndWarningAtLessThanEqualAndDeadlineAfter(SlaStatus status, Instant warningAt,
                                                                           Instant deadline);

    /** Échéance dépassée et pas encore résolu → BREACHED. */
    List<SlaTracker> findByStatusInAndResolvedAtIsNullAndDeadlineLessThanEqual(Collection<SlaStatus> statuses,
                                                                               Instant deadline);

    /**
     * Escalades restées en attente (département injoignable) → à relancer, quel que soit le statut :
     * une escalade manuelle peut viser un suivi encore ON_TRACK ou AT_RISK.
     */
    List<SlaTracker> findByEscalationPendingTrueAndResolvedAtIsNull();

    /** Toujours en retard longtemps après l'échéance → escalade de niveau 2. */
    List<SlaTracker> findByStatusAndEscalationLevelAndResolvedAtIsNullAndDeadlineLessThanEqual(
            SlaStatus status, int escalationLevel, Instant deadline);
}
