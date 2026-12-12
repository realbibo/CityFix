package tn.esprit.cityfix.department.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.DepartmentCode;
import tn.esprit.cityfix.department.repository.DepartmentRepository;

import java.util.List;

/** Crée les 5 départements du MVP au premier démarrage (table vide uniquement). */
@Component
@ConditionalOnProperty(name = "cityfix.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DepartmentDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DepartmentDataSeeder.class);

    private final DepartmentRepository departments;

    public DepartmentDataSeeder(DepartmentRepository departments) {
        this.departments = departments;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (departments.count() > 0) {
            return;
        }
        List<Department> defaults = List.of(
                new Department(DepartmentCode.ROADS, "Voirie", "voirie@cityfix.tn", "+216 71 000 001"),
                new Department(DepartmentCode.LIGHTING, "Éclairage public", "eclairage@cityfix.tn", "+216 71 000 002"),
                new Department(DepartmentCode.WASTE, "Gestion des déchets", "dechets@cityfix.tn", "+216 71 000 003"),
                new Department(DepartmentCode.WATER, "Eau et assainissement", "eau@cityfix.tn", "+216 71 000 004"),
                new Department(DepartmentCode.GREEN, "Espaces verts", "espaces-verts@cityfix.tn", "+216 71 000 005"));
        departments.saveAll(defaults);
        log.info("{} départements créés par défaut", defaults.size());
    }
}
