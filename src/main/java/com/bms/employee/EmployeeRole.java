package com.bms.employee;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="employee_role")
public class EmployeeRole {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  public String name;
  @Column(name="deleted_at") public Instant deletedAt;
  @Version public long version;
}
