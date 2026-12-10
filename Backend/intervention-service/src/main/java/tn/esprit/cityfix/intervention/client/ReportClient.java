package tn.esprit.cityfix.intervention.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel SYNCHRONE Intervention → Signalement.
 * "report-service" est le nom dans Eureka : pas d'URL en dur, le load balancer choisit une instance.
 * Si l'appel échoue (service arrêté, timeout, circuit ouvert), ReportClientFallback répond à la place.
 */
@FeignClient(name = "report-service", fallbackFactory = ReportClientFallback.class)
public interface ReportClient {

    @GetMapping("/api/reports/{id}")
    ReportDto getReport(@PathVariable("id") String id);
}
