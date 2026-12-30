package tn.esprit.cityfix.intervention.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel SYNCHRONE Intervention → Signalement.
 * La Gateway valide le JWT et choisit une instance via Eureka.
 * Si l'appel échoue (service arrêté, timeout, circuit ouvert), ReportClientFallback répond à la place.
 */
@FeignClient(name = "report-service", url = "${GATEWAY_URL:http://${GATEWAY_HOST:localhost}:8080}", fallbackFactory = ReportClientFallback.class)
public interface ReportClient {

    @GetMapping("/api/reports/{id}")
    ReportDto getReport(@PathVariable("id") String id, @RequestHeader("Authorization") String authorization);
}
