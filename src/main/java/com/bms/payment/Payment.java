package com.bms.payment;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
@Entity @Table(name="payment")
public class Payment {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="project_id") public Long projectId;
  public BigDecimal amount;
  @Column(name="received_on") public LocalDate receivedOn;
  public String description;
  @Column(name="created_by") public Long createdBy;
  @Column(name="voided_at") public Instant voidedAt;
  @Column(name="void_reason") public String voidReason;
  public String status = "RECEIVED";
  @Version public long version;
}
