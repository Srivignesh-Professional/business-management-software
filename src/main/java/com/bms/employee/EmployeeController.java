package com.bms.employee;
import com.bms.business.BusinessService.Credentials;
import com.bms.common.Tenant;
import com.bms.project.ProjectManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin")
public class EmployeeController {
  private final EmployeeManager mgr; private final ProjectManager projects; private final Tenant tenant;
  public EmployeeController(EmployeeManager m, ProjectManager p, Tenant t){ mgr=m; projects=p; tenant=t; }
  private static final String D = "yyyy-MM-dd";
  @GetMapping("/employees") String list(Authentication a, Model m) {
    Long b = tenant.id(a); m.addAttribute("items", mgr.list(b)); m.addAttribute("roles", mgr.roles(b)); m.addAttribute("roleNames", mgr.roleNames(b)); m.addAttribute("title", "Employees"); return "employees";
  }
  @PostMapping("/employees") String create(Authentication a, @RequestParam String name, @RequestParam Long roleId, @RequestParam BigDecimal salary,
      @RequestParam @DateTimeFormat(pattern=D) LocalDate joinedOn, @RequestParam @DateTimeFormat(pattern=D) LocalDate dateOfBirth, @RequestParam String email, @RequestParam String mobile, Model m) {
    return creds(m, mgr.create(tenant.id(a), name, roleId, salary, joinedOn, dateOfBirth, email, mobile), "Employee created");
  }
  @GetMapping("/employees/{id}") String detail(Authentication a, @PathVariable Long id, Model m) {
    Long b = tenant.id(a); m.addAttribute("e", mgr.get(b, id)); m.addAttribute("roles", mgr.roles(b)); m.addAttribute("projects", projects.list(b)); m.addAttribute("have", mgr.projectIds(b, id)); m.addAttribute("title", "Employee"); return "employee";
  }
  @PostMapping("/employees/{id}") String update(Authentication a, @PathVariable Long id, @RequestParam String name, @RequestParam Long roleId, @RequestParam BigDecimal salary,
      @RequestParam @DateTimeFormat(pattern=D) LocalDate joinedOn, @RequestParam @DateTimeFormat(pattern=D) LocalDate dateOfBirth, @RequestParam String email, @RequestParam String mobile) {
    mgr.update(tenant.id(a), id, name, roleId, salary, joinedOn, dateOfBirth, email, mobile); return "redirect:/admin/employees/" + id;
  }
  @PostMapping("/employees/{id}/active") String active(Authentication a, @PathVariable Long id, @RequestParam boolean value){ mgr.setActive(tenant.id(a), id, value); return "redirect:/admin/employees/" + id; }
  @PostMapping("/employees/{id}/delete") String delete(Authentication a, @PathVariable Long id){ mgr.delete(tenant.id(a), id); return "redirect:/admin/employees"; }
  @PostMapping("/employees/{id}/reset-password") String reset(Authentication a, @PathVariable Long id, Model m){ return creds(m, mgr.resetPassword(tenant.id(a), id), "Password reset"); }
  @PostMapping("/employees/{id}/projects") String projects(Authentication a, @PathVariable Long id, @RequestParam(required=false) List<Long> projectIds){ mgr.setProjects(tenant.id(a), id, projectIds); return "redirect:/admin/employees/" + id; }
  @PostMapping("/employee-roles") String createRole(Authentication a, @RequestParam String name){ mgr.createRole(tenant.id(a), name); return "redirect:/admin/employees"; }
  @PostMapping("/employee-roles/{id}") String renameRole(Authentication a, @PathVariable Long id, @RequestParam String name){ mgr.renameRole(tenant.id(a), id, name); return "redirect:/admin/employees"; }
  @PostMapping("/employee-roles/{id}/delete") String deleteRole(Authentication a, @PathVariable Long id){ mgr.deleteRole(tenant.id(a), id); return "redirect:/admin/employees"; }
  private String creds(Model m, Credentials c, String title){ m.addAttribute("creds", c); m.addAttribute("title", title); m.addAttribute("back", "/admin/employees"); return "credentials"; }
}
