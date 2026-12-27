package com.bms.project;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="project")
public class Project {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="client_id") public Long clientId;
  @Column(name="service_id") public Long serviceId;
  public String name; public String status = "ONGOING"; public int quantity;
  @Column(name="approx_amount") public BigDecimal approxAmount;
  @Column(name="start_date") public LocalDate startDate;
  @Column(name="end_date") public LocalDate endDate;
  @Column(name="closed_at") public Instant closedAt;
  @Version public long version;
}
