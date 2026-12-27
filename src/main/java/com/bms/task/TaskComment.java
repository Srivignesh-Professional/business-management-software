package com.bms.task;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="task_comment")
public class TaskComment {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="task_id") public Long taskId;
  @Column(name="author_id") public Long authorId;
  public String body;
  @Column(name="created_at", insertable=false, updatable=false) public Instant createdAt;
}
