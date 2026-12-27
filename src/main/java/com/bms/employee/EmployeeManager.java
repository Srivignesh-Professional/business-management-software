package com.bms.employee;
import com.bms.auth.*;
import com.bms.business.BusinessService.Credentials;
import com.bms.common.Tenant;
import com.bms.project.ProjectRepository;
import com.bms.task.TaskRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class EmployeeManager {
  public static final List<String> OPEN = List.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL");
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  @org.springframework.beans.factory.annotation.Autowired com.bms.auth.AccountNumbers numbers;
  private final AppUserRepository users; private final EmployeeRoleRepository roles; private final LoginIdGenerator ids; private final PasswordEncoder enc;
  private final JdbcTemplate jdbc; private final ProjectRepository projects; private final TaskRepository tasks;
  public EmployeeManager(AppUserRepository u, EmployeeRoleRepository r, LoginIdGenerator i, PasswordEncoder e, JdbcTemplate j, ProjectRepository p, TaskRepository t){ users=u; roles=r; ids=i; enc=e; jdbc=j; projects=p; tasks=t; }

  // ---- roles (label only, soft delete)
  @Transactional(readOnly=true) public List<EmployeeRole> roles(Long b){ return roles.findByBusinessIdAndDeletedAtIsNullOrderByName(b); }
  @Transactional(readOnly=true) public Map<Long,String> roleNames(Long b){ return roles.findByBusinessId(b).stream().collect(Collectors.toMap(r -> r.id, r -> r.name)); }
  public void createRole(Long b, String name) {
    if (name.isBlank()) throw new IllegalArgumentException("Role name is required.");
    if (roles.existsByBusinessIdAndNameIgnoreCaseAndDeletedAtIsNull(b, name.trim())) throw new IllegalArgumentException("That role already exists.");
    var r = new EmployeeRole(); r.businessId = b; r.name = name.trim(); roles.save(r); audit.log(b, "ROLE_CREATED", "employee_role", r.id, r.name);
  }
  public void renameRole(Long b, Long id, String name) {
    var r = roles.findByIdAndBusinessIdAndDeletedAtIsNull(id, b).orElseThrow(Tenant::missing);
    if (!r.name.equalsIgnoreCase(name.trim()) && roles.existsByBusinessIdAndNameIgnoreCaseAndDeletedAtIsNull(b, name.trim())) throw new IllegalArgumentException("That role already exists.");
    r.name = name.trim(); audit.log(b, "ROLE_RENAMED", "employee_role", id, r.name);
  }
  public void deleteRole(Long b, Long id) {
    var r = roles.findByIdAndBusinessIdAndDeletedAtIsNull(id, b).orElseThrow(Tenant::missing);
    if (users.existsByBusinessIdAndEmployeeRoleIdAndDeletedAtIsNull(b, id)) throw new IllegalStateException("An employee still has this role.");
    r.deletedAt = Instant.now(); audit.log(b, "ROLE_DELETED", "employee_role", id, r.name);
  }

  // ---- employees
  @Transactional(readOnly=true) public List<AppUser> list(Long b){ return users.findByBusinessIdAndRoleAndDeletedAtIsNullOrderByName(b, AppUser.Role.EMPLOYEE); }
  @Transactional(readOnly=true) public Map<Long,String> names(Long b){ return users.findByBusinessId(b).stream().collect(Collectors.toMap(u -> u.id, u -> u.name)); }
  @Transactional(readOnly=true) public Set<Long> unavailable(Long b){ return users.findByBusinessId(b).stream().filter(u -> u.status != AppUser.Status.ACTIVE || u.deletedAt != null).map(u -> u.id).collect(Collectors.toSet()); }
  @Transactional(readOnly=true) public AppUser get(Long b, Long id){ return users.findByIdAndBusinessId(id, b).filter(u -> u.role == AppUser.Role.EMPLOYEE && u.deletedAt == null).orElseThrow(Tenant::missing); }

  public Credentials create(Long b, String name, Long roleId, BigDecimal salary, LocalDate joined, LocalDate dob, String email, String mobile) {
    var u = new AppUser(); u.businessId = b; u.role = AppUser.Role.EMPLOYEE;
    fill(b, u, name, roleId, salary, joined, dob, email, mobile, true);
    var acc = numbers.next(b); u.loginId = acc.loginId(); u.userNo = acc.userNo();
    String pw = ids.tempPassword(); u.passwordHash = enc.encode(pw); users.save(u); audit.log(b, "EMPLOYEE_CREATED", "app_user", u.id, u.loginId); return new Credentials(u.loginId, pw);
  }
  public void update(Long b, Long id, String name, Long roleId, BigDecimal salary, LocalDate joined, LocalDate dob, String email, String mobile) {
    var u = get(b, id); fill(b, u, name, roleId, salary, joined, dob, email, mobile, !u.email.equalsIgnoreCase(email.trim())); audit.log(b, "EMPLOYEE_UPDATED", "app_user", id, u.loginId);
  }
  private void fill(Long b, AppUser u, String name, Long roleId, BigDecimal salary, LocalDate joined, LocalDate dob, String email, String mobile, boolean checkEmail) {
    if (name.isBlank() || email.isBlank()) throw new IllegalArgumentException("Name and email are required.");
    if (salary == null || salary.signum() <= 0) throw new IllegalArgumentException("Salary must be greater than zero.");
    if (dob == null || !dob.isBefore(LocalDate.now())) throw new IllegalArgumentException("Date of birth must be in the past.");
    if (joined == null) throw new IllegalArgumentException("Date of joining is required.");
    if (!mobile.matches("\\+?\\d{10,15}")) throw new IllegalArgumentException("Mobile must be 10 to 15 digits with an optional leading +.");
    roles.findByIdAndBusinessIdAndDeletedAtIsNull(roleId, b).orElseThrow(() -> new IllegalArgumentException("Choose a role."));
    if (checkEmail && users.existsByBusinessIdAndEmailIgnoreCase(b, email.trim())) throw new IllegalArgumentException("That email is already used in this business.");
    u.name = name.trim(); u.employeeRoleId = roleId; u.salary = salary; u.joinedOn = joined; u.dateOfBirth = dob; u.email = email.trim(); u.phone = mobile;
  }
  public void setActive(Long b, Long id, boolean active){ get(b, id).status = active ? AppUser.Status.ACTIVE : AppUser.Status.INACTIVE; audit.log(b, active ? "EMPLOYEE_REACTIVATED" : "EMPLOYEE_INACTIVATED", "app_user", id, null); }
  public void delete(Long b, Long id){ var u = get(b, id); u.deletedAt = Instant.now(); u.status = AppUser.Status.INACTIVE; audit.log(b, "EMPLOYEE_DELETED", "app_user", id, u.loginId); }
  public Credentials resetPassword(Long b, Long id) {
    var u = get(b, id); String pw = ids.tempPassword(); u.passwordHash = enc.encode(pw); u.mustChangePassword = true; u.failedAttempts = 0; u.lockedUntil = null; audit.log(b, "EMPLOYEE_PASSWORD_RESET", "app_user", id, u.loginId); return new Credentials(u.loginId, pw);
  }

  // ---- project assignment
  @Transactional(readOnly=true) public Set<Long> projectIds(Long b, Long id){ return new HashSet<>(jdbc.queryForList("select project_id from project_member where user_id=? and business_id=?", Long.class, id, b)); }
  public void setProjects(Long b, Long id, List<Long> wanted) {
    get(b, id); Set<Long> want = wanted == null ? Set.of() : new HashSet<>(wanted); Set<Long> have = projectIds(b, id);
    for (Long p : have) if (!want.contains(p)) {
      if (tasks.existsByBusinessIdAndProjectIdAndAssigneeIdAndStatusIn(b, p, id, OPEN)) throw new IllegalStateException("The employee has open tasks in a project you are removing.");
      jdbc.update("delete from project_member where project_id=? and user_id=? and business_id=?", p, id, b);
    }
    for (Long p : want) if (!have.contains(p)) {
      projects.findByIdAndBusinessId(p, b).orElseThrow(Tenant::missing);
      jdbc.update("insert into project_member(project_id,user_id,business_id) values(?,?,?)", p, id, b);
    }
  }
  @Transactional(readOnly=true) public Map<Long,Set<Long>> membersByProject(Long b) {
    var m = new HashMap<Long,Set<Long>>();
    for (var r : jdbc.queryForList("select project_id, user_id from project_member where business_id=?", b)) m.computeIfAbsent(((Number) r.get("project_id")).longValue(), k -> new HashSet<>()).add(((Number) r.get("user_id")).longValue());
    return m;
  }
  @Transactional(readOnly=true) public List<com.bms.project.Project> projectsOf(Long b, Long id){ return projectIds(b, id).stream().map(p -> projects.findByIdAndBusinessId(p, b).orElse(null)).filter(Objects::nonNull).toList(); }
}
