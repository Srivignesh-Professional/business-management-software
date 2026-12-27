package com.bms.spending;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="spending")
public class Spending {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="project_id") public Long projectId;
  @Column(name="category_id") public Long categoryId;
  public BigDecimal amount;
  @Column(name="spent_on") public LocalDate spentOn;
  public String description;
  @Column(name="created_by") public Long createdBy;
  @Column(name="voided_at") public Instant voidedAt;
  @Column(name="void_reason") public String voidReason;
  @Version public long version;
}
