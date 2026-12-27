package com.bms.task;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TaskCommentRepository extends JpaRepository<TaskComment, Long> { List<TaskComment> findByBusinessIdAndTaskIdOrderById(Long b, Long t); }
