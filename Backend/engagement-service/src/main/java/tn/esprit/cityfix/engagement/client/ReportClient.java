package tn.esprit.cityfix.engagement.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel SYNCHRONE Engagement → Signalement : il faut savoir si le signalement existe et son statut
 * avant d'enregistrer un vote, un commentaire ou une note.
 * "report-service" est le nom dans Eureka : pas d'URL en dur, le load balancer choisit une instance.
 */
@FeignClient(name = "report-service", fallbackFactory = ReportClientFallback.class)
public interface ReportClient {

    @GetMapping("/api/reports/{id}")
    ReportDto getReport(@PathVariable("id") String id);
}
