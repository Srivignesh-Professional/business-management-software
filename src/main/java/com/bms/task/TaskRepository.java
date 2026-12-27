package com.bms.task;
import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface TaskRepository extends JpaRepository<Task, Long> {
  List<Task> findByBusinessIdAndProjectIdOrderBySequenceNo(Long b, Long p);
  List<Task> findByBusinessIdAndProjectIdAndAssigneeIdIsNullAndStatusOrderBySequenceNoDesc(Long b, Long p, String status);
  boolean existsByBusinessIdAndProjectIdAndStatusIn(Long b, Long p, List<String> statuses);
  List<Task> findByBusinessIdOrderByDueDate(Long b);
  List<Task> findByBusinessIdAndAssigneeIdOrderByDueDate(Long b, Long u);
  java.util.Optional<Task> findByIdAndBusinessId(Long id, Long b);
  boolean existsByBusinessIdAndProjectIdAndAssigneeIdAndStatusIn(Long b, Long p, Long u, List<String> st);
  @Query("select coalesce(max(t.sequenceNo),0) from Task t where t.businessId=:b and t.projectId=:p") int maxSeq(@Param("b") Long b, @Param("p") Long p);
}
