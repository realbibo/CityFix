package tn.esprit.cityfix.department.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.cityfix.department.entity.Department;
import tn.esprit.cityfix.department.entity.DepartmentCode;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByCode(DepartmentCode code);

    boolean existsByCode(DepartmentCode code);
}
