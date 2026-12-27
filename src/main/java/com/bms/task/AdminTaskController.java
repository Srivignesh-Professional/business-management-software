package com.bms.task;
import com.bms.common.Tenant;
import com.bms.employee.EmployeeManager;
import com.bms.project.ProjectManager;
import java.time.LocalDate;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/tasks")
public class AdminTaskController {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.BizClock clock;
  private final TaskManager mgr; private final EmployeeManager emps; private final ProjectManager projects; private final Tenant tenant;
  public AdminTaskController(TaskManager m, EmployeeManager e, ProjectManager p, Tenant t){ mgr=m; emps=e; projects=p; tenant=t; }
  @GetMapping String list(Authentication a, @RequestParam(required=false) String status, Model m) {
    Long b = tenant.id(a); var ps = projects.list(b);
    m.addAttribute("items", mgr.all(b, status)); m.addAttribute("assignedOn", TaskManager.assignedOn(mgr.all(b, status), clock.zone(b))); m.addAttribute("members", emps.membersByProject(b)); m.addAttribute("status", status); m.addAttribute("projects", ps.stream().filter(p -> "ONGOING".equals(p.status)).toList());
    m.addAttribute("projectNames", ps.stream().collect(Collectors.toMap(p -> p.id, p -> p.name))); m.addAttribute("names", emps.names(b)); m.addAttribute("unavailable", emps.unavailable(b));
    m.addAttribute("employees", emps.list(b).stream().filter(u -> u.status == com.bms.auth.AppUser.Status.ACTIVE).toList()); m.addAttribute("me", tenant.user(a).id); m.addAttribute("admins", mgr.admins(b)); m.addAttribute("title", "Tasks"); return "tasks";
  }
  @PostMapping String create(Authentication a, @RequestParam Long projectId, @RequestParam String title, @RequestParam(defaultValue="") String description, @RequestParam(defaultValue="NORMAL") String priority,
      @RequestParam(required=false) @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dueDate, @RequestParam(required=false) Long assigneeId) {
    mgr.create(tenant.id(a), projectId, title, description, priority, dueDate, assigneeId); return "redirect:/admin/tasks";
  }
  @GetMapping("/mine") String mine(Authentication a, Model m) {
    var u = tenant.user(a); var l = mgr.mine(u.businessId, u.id, null, null);
    m.addAttribute("items", l); m.addAttribute("assignedOn", TaskManager.assignedOn(l, clock.zone(u.businessId))); m.addAttribute("title", "My tasks"); return "admin-my-tasks";
  }
  @PostMapping("/{id}/start") String start(Authentication a, @PathVariable Long id){ var u = tenant.user(a); mgr.start(u.businessId, u.id, id); return "redirect:/admin/tasks/mine"; }
  @PostMapping("/{id}/done") String done(Authentication a, @PathVariable Long id){ var u = tenant.user(a); mgr.getMine(u.businessId, u.id, id); mgr.close(u.businessId, u.id, id); return "redirect:/admin/tasks/mine"; }
  @GetMapping("/{id}") String detail(Authentication a, @PathVariable Long id, Model m) {
    Long b = tenant.id(a); m.addAttribute("t", mgr.get(b, id)); m.addAttribute("comments", mgr.comments(b, id)); m.addAttribute("names", emps.names(b)); m.addAttribute("admin", true); m.addAttribute("base", "/admin/tasks"); m.addAttribute("title", "Task"); return "task";
  }
  @PostMapping("/{id}/assign") String assign(Authentication a, @PathVariable Long id, @RequestParam Long assigneeId){ mgr.assign(tenant.id(a), id, assigneeId); return "redirect:/admin/tasks"; }
  @PostMapping("/{id}/approve") String approve(Authentication a, @PathVariable Long id){ mgr.approve(tenant.id(a), tenant.user(a).id, id); return "redirect:/admin/tasks"; }
  @PostMapping("/{id}/reject") String reject(Authentication a, @PathVariable Long id, @RequestParam String comment){ mgr.reject(tenant.id(a), tenant.user(a).id, id, comment); return "redirect:/admin/tasks"; }
  @PostMapping("/{id}/close") String close(Authentication a, @PathVariable Long id){ mgr.close(tenant.id(a), tenant.user(a).id, id); return "redirect:/admin/tasks"; }
  @PostMapping("/{id}/cancel") String cancel(Authentication a, @PathVariable Long id){ mgr.cancel(tenant.id(a), id); return "redirect:/admin/tasks"; }
  @PostMapping("/{id}/comment") String comment(Authentication a, @PathVariable Long id, @RequestParam String body){ var u = tenant.user(a); mgr.get(u.businessId, id); mgr.addComment(u.businessId, u.id, id, body); return "redirect:/admin/tasks/" + id; }
}
