package tn.esprit.cityfix.engagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.cityfix.engagement.entity.Feedback;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    /** Agrégat calculé par la base : inutile de charger toutes les notes en mémoire. */
    interface Stats {
        long getCount();

        Double getAverage();
    }

    boolean existsByReportIdAndCitizenId(String reportId, String citizenId);

    List<Feedback> findByReportIdOrderByCreatedAtDesc(String reportId);

    @Query("select count(f) as count, avg(f.rating) as average from Feedback f where f.reportId = :reportId")
    Stats statsByReport(@Param("reportId") String reportId);

    @Query("select count(f) as count, avg(f.rating) as average from Feedback f where f.departmentCode = :dept")
    Stats statsByDepartment(@Param("dept") String dept);

    @Query("select count(f) as count, avg(f.rating) as average from Feedback f")
    Stats statsOverall();
}
