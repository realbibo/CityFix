package tn.esprit.cityfix.sla.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Appel SYNCHRONE SLA → Département : lors d'une escalade, il faut savoir QUI alerter
 * (le responsable du département) pour continuer. "department-service" est le nom dans Eureka :
 * pas d'URL en dur. En cas d'échec (service arrêté, timeout, circuit ouvert),
 * {@link DepartmentClientFallback} répond à la place.
 */
@FeignClient(name = "department-service", fallbackFactory = DepartmentClientFallback.class)
public interface DepartmentClient {

    @GetMapping("/api/departments/{code}")
    DepartmentDto getDepartment(@PathVariable("code") String code);
}
