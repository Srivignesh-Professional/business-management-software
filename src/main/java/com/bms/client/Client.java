package com.bms.client;
import jakarta.persistence.*;
@Entity @Table(name="client")
public class Client {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  public String name; public String status = "PENDING";
  @Column(name="contact_name") public String contactName; public String phone; public String email; public String notes;
  @Version public long version;
}
