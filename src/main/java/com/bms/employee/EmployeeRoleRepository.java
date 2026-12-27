package com.bms.employee;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EmployeeRoleRepository extends JpaRepository<EmployeeRole, Long> {
  List<EmployeeRole> findByBusinessIdAndDeletedAtIsNullOrderByName(Long b);
  List<EmployeeRole> findByBusinessId(Long b);
  Optional<EmployeeRole> findByIdAndBusinessIdAndDeletedAtIsNull(Long id, Long b);
  boolean existsByBusinessIdAndNameIgnoreCaseAndDeletedAtIsNull(Long b, String name);
}
