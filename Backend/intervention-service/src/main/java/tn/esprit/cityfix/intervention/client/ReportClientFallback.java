package tn.esprit.cityfix.intervention.client;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Plan B quand Signalement ne répond pas.
 * - 404 : le signalement n'existe pas → on le dit (ce n'est pas une panne).
 * - autre erreur / circuit ouvert → ReportServiceUnavailableException : l'intervention
 *   reste PLANNED et sera complétée plus tard (règle de la conception).
 */
@Slf4j
@Component
public class ReportClientFallback implements FallbackFactory<ReportClient> {

    @Override
    public ReportClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw new ReportNotFoundException(id);
            }
            log.warn("Signalement injoignable pour {} : {}", id, cause.toString());
            throw new ReportServiceUnavailableException(
                    "Service Signalement indisponible : l'intervention reste PLANNED, réessayez plus tard.");
        };
    }
}
