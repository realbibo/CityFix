package tn.esprit.cityfix.sla.client;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * Plan B quand Département ne répond pas.
 * - 404 : le département n'existe pas → ce n'est pas une panne, on le dit.
 * - autre erreur / circuit ouvert → l'escalade est mise en attente et relancée au prochain contrôle.
 */
@Component
public class DepartmentClientFallback implements FallbackFactory<DepartmentClient> {

    private static final Logger log = LoggerFactory.getLogger(DepartmentClientFallback.class);

    @Override
    public DepartmentClient create(Throwable cause) {
        return code -> {
            if (cause instanceof FeignException.NotFound) {
                throw new DepartmentNotFoundException(code);
            }
            log.warn("Département {} injoignable : {}", code, cause.toString());
            throw new DepartmentUnavailableException(code);
        };
    }
}
