package tn.esprit.cityfix.engagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.cityfix.engagement.entity.PriorityBoost;

import java.util.List;

public interface PriorityBoostRepository extends JpaRepository<PriorityBoost, String> {

    List<PriorityBoost> findByPublishedFalse();

    /**
     * Deux votes simultanés peuvent atteindre le seuil ensemble : ON CONFLICT DO NOTHING garde une seule ligne
     * sans faire échouer le second vote.
     *
     * @return 1 si la ligne vient d'être créée, 0 si la priorité avait déjà été relevée
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into priority_boosts (report_id, votes, published, created_at)
            values (:reportId, :votes, false, current_timestamp)
            on conflict do nothing""")
    int insertIfAbsent(@Param("reportId") String reportId, @Param("votes") long votes);
}
