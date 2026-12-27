package com.bms.project;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProjectRepository extends JpaRepository<Project, Long> {
  List<Project> findByBusinessIdOrderByIdDesc(Long b);
  List<Project> findByBusinessIdAndClientIdOrderByIdDesc(Long b, Long c);
  Optional<Project> findByIdAndBusinessId(Long id, Long b);
  boolean existsByBusinessIdAndServiceIdAndStatus(Long b, Long s, String st);
  boolean existsByBusinessIdAndClientIdAndStatus(Long b, Long c, String st);
  boolean existsByBusinessIdAndClientIdAndServiceIdAndStatus(Long b, Long c, Long s, String st);
}
