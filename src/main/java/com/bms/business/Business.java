package com.bms.business;
import jakarta.persistence.*;
@Entity @Table(name="business")
public class Business {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  public String name; public String status = "ACTIVE"; public String currency = "INR";
  @Column(name="time_zone") public String timeZone = "Asia/Kolkata";
  @Column(name="logo_bytes") public byte[] logoBytes;
  @Column(name="logo_content_type") public String logoContentType;
  @Column(updatable=false) public Integer code;
  @Column(name="color_primary") public String colorPrimary = "#7BC4C4";
  @Column(name="color_secondary") public String colorSecondary = "#1F6F72";
  @Column(name="color_tertiary") public String colorTertiary = "#F0EEE9";
  @Column(name="font_family") public String fontFamily = "Inter";
  @Column(name="font_style") public String fontStyle = "normal";
  @Column(name="favicon_bytes") public byte[] faviconBytes;
  @Column(name="favicon_content_type") public String faviconContentType;
  @Version public long version;
}
