package com.bms.spending;
import jakarta.persistence.*;
@Entity @Table(name="spending_category")
public class SpendingCategory {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  public String name;
}
