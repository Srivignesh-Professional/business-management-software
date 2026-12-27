package com.bms.servicecatalog;
import jakarta.persistence.*;
@Entity @Table(name="service")
public class CatalogService {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  public String name; public String description; public String status = "ACTIVE";
  @Version public long version;
}
