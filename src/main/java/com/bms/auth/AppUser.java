package com.bms.auth;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="app_user")
public class AppUser {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
  @Column(name="business_id") public Long businessId;
  @Column(name="login_id") public String loginId;
  public String name; public String email;
  @Column(name="password_hash") public String passwordHash;
  @Enumerated(EnumType.STRING) public Role role;
  @Enumerated(EnumType.STRING) public Status status = Status.ACTIVE;
  @Column(name="must_change_password") public boolean mustChangePassword = true;
  @Column(name="failed_attempts") public int failedAttempts;
  @Column(name="locked_until") public Instant lockedUntil;
  @Column(name="deleted_at") public Instant deletedAt;
  public String phone;
  @Column(name="employee_role_id") public Long employeeRoleId;
  public java.math.BigDecimal salary;
  @Column(name="joined_on") public java.time.LocalDate joinedOn;
  @Column(name="date_of_birth") public java.time.LocalDate dateOfBirth;
  @Column(name="user_no") public Integer userNo;
  @Version public long version;
  public enum Role { SUPERADMIN, ADMIN, EMPLOYEE }
  public enum Status { ACTIVE, INACTIVE, CLOSED }
}
