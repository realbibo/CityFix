package tn.esprit.cityfix.department.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.department.entity.DepartmentCode;
import tn.esprit.cityfix.department.entity.Zone;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Long> {

    @EntityGraph(attributePaths = "department")
    List<Zone> findAllByOrderByNameAsc();

    @EntityGraph(attributePaths = "department")
    List<Zone> findByDepartmentCodeOrderByNameAsc(DepartmentCode code);

    boolean existsByDepartmentId(Long departmentId);

    boolean existsByNameAndDepartmentId(String name, Long departmentId);
}
