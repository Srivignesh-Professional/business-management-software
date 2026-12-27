package com.bms.task;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="task")
public class Task {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="project_id") public Long projectId;
  @Column(name="assignee_id") public Long assigneeId;
  @Column(name="sequence_no") public int sequenceNo;
  public String title; public String description; public String priority = "NORMAL";
  @Column(name="due_date") public LocalDate dueDate;
  public String status = "CREATED";   // TODO, IN_PROGRESS, PENDING_APPROVAL, CLOSED, CANCELLED
  @Column(name="submitted_by") public Long submittedBy;
  @Column(name="submitted_at") public Instant submittedAt;
  @Column(name="rejected_at") public Instant rejectedAt;
  @Column(name="approved_by") public Long approvedBy;
  @Column(name="approved_at") public Instant approvedAt;
  @Column(name="assigned_at") public Instant assignedAt;
  @Version public long version;
}
