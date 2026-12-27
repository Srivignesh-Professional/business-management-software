package com.bms.servicecatalog;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CatalogServiceRepository extends JpaRepository<CatalogService, Long> {
  List<CatalogService> findByBusinessIdOrderByName(Long b);
  List<CatalogService> findByBusinessIdAndStatusOrderByName(Long b, String status);
  Optional<CatalogService> findByIdAndBusinessId(Long id, Long b);
  boolean existsByBusinessIdAndNameIgnoreCase(Long b, String name);
}
