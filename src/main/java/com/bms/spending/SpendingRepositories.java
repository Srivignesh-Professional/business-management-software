package com.bms.spending;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
interface SpendingCategoryRepository extends JpaRepository<SpendingCategory, Long> {
  List<SpendingCategory> findByBusinessIdOrderByName(Long b);
  boolean existsByBusinessIdAndNameIgnoreCase(Long b, String name);
  Optional<SpendingCategory> findByIdAndBusinessId(Long id, Long b);
}
interface SpendingRepository extends JpaRepository<Spending, Long> {
  List<Spending> findByBusinessIdOrderBySpentOnDescIdDesc(Long b);
  Optional<Spending> findByIdAndBusinessId(Long id, Long b);
}
