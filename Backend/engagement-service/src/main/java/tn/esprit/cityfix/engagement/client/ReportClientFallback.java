package tn.esprit.cityfix.engagement.client;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.cityfix.engagement.exception.ApiException;

/**
 * Appelé quand Signalement ne donne pas de réponse exploitable.
 * - 404 : le signalement n'existe pas, ce n'est pas une panne → 404.
 * - arrêt, timeout ou circuit ouvert → 503 et rien n'est enregistré (règle de la conception).
 */
@Slf4j
@Component
public class ReportClientFallback implements FallbackFactory<ReportClient> {

    @Override
    public ReportClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw ApiException.notFound("Signalement introuvable : " + id);
            }
            log.warn("Signalement injoignable pour {} : {}", id, cause.toString());
            throw ApiException.unavailable(
                    "Service Signalement indisponible : rien n'a été enregistré, réessayez dans quelques secondes.");
        };
    }
}
