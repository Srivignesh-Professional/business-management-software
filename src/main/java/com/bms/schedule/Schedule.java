package com.bms.schedule;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="schedule")
public class Schedule {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  public String name;
  @Column(name="start_date") public LocalDate startDate;
  @Column(name="end_date") public LocalDate endDate;
  @Column(name="created_by") public Long createdBy;
  @Column(name="deleted_at") public Instant deletedAt;
  @Column(name="delete_reason") public String deleteReason;
  @Version public long version;
}
