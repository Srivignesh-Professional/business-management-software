package com.bms.task;
import com.bms.common.Tenant;
import com.bms.employee.EmployeeManager;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** Employee self-service. Every lookup is limited to the signed-in employee; others get 404. */
@Controller @RequestMapping("/me")
public class MeController {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.BizClock clock;
  private final TaskManager mgr; private final EmployeeManager emps; private final Tenant tenant;
  public MeController(TaskManager m, EmployeeManager e, Tenant t){ mgr=m; emps=e; tenant=t; }
  @GetMapping("/projects") String projects(Authentication a, Model m){ var u = tenant.user(a); m.addAttribute("items", emps.projectsOf(u.businessId, u.id)); m.addAttribute("title", "My projects"); return "my-projects"; }
  @GetMapping("/tasks") String tasks(Authentication a, @RequestParam(required=false) String status, @RequestParam(required=false) @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate dueBy, Model m) {
    var u = tenant.user(a); m.addAttribute("items", mgr.mine(u.businessId, u.id, status, dueBy)); m.addAttribute("assignedOn", TaskManager.assignedOn(mgr.mine(u.businessId, u.id, status, dueBy), clock.zone(u.businessId))); m.addAttribute("status", status); m.addAttribute("title", "My tasks"); return "my-tasks";
  }
  @GetMapping("/tasks/{id}") String task(Authentication a, @PathVariable Long id, Model m) {
    var u = tenant.user(a); m.addAttribute("t", mgr.getMine(u.businessId, u.id, id)); m.addAttribute("comments", mgr.comments(u.businessId, id)); m.addAttribute("names", emps.names(u.businessId));
    m.addAttribute("admin", false); m.addAttribute("base", "/me/tasks"); m.addAttribute("title", "Task"); return "task";
  }
  @PostMapping("/tasks/{id}/start") String start(Authentication a, @PathVariable Long id){ var u = tenant.user(a); mgr.start(u.businessId, u.id, id); return "redirect:/me/tasks/" + id; }
  @PostMapping("/tasks/{id}/submit") String submit(Authentication a, @PathVariable Long id){ var u = tenant.user(a); mgr.submit(u.businessId, u.id, id); return "redirect:/me/tasks/" + id; }
  @PostMapping("/tasks/{id}/comment") String comment(Authentication a, @PathVariable Long id, @RequestParam String body){ var u = tenant.user(a); mgr.getMine(u.businessId, u.id, id); mgr.addComment(u.businessId, u.id, id, body); return "redirect:/me/tasks/" + id; }
  @GetMapping("/profile") String profile(Authentication a, Model m){ m.addAttribute("u", tenant.user(a)); m.addAttribute("title", "My profile"); return "profile"; }   // salary is never exposed
}
