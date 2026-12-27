package com.bms.schedule;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {
  List<Schedule> findByBusinessIdOrderByStartDateDesc(Long b);
  Optional<Schedule> findByIdAndBusinessId(Long id, Long b);
}
