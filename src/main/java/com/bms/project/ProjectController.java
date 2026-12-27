package com.bms.project;
import com.bms.client.ClientManager;
import com.bms.common.Tenant;
import com.bms.servicecatalog.CatalogServiceManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/projects")
public class ProjectController {
  @org.springframework.beans.factory.annotation.Autowired private com.bms.payment.PaymentRepository payments;
  private final ProjectManager mgr; private final ClientManager clients; private final CatalogServiceManager services; private final Tenant tenant;
  public ProjectController(ProjectManager m, ClientManager c, CatalogServiceManager s, Tenant t){ mgr=m; clients=c; services=s; tenant=t; }
  @GetMapping String list(Authentication a, Model m) {
    Long b = tenant.id(a);
    m.addAttribute("items", mgr.list(b)); m.addAttribute("clients", clients.ongoing(b)); m.addAttribute("services", services.active(b));
    m.addAttribute("clientNames", clients.names(b)); m.addAttribute("clientServices", clients.ongoing(b).stream().collect(java.util.stream.Collectors.toMap(c -> c.id, c -> clients.serviceIds(b, c.id).stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(","))))); m.addAttribute("title", "Projects"); return "projects";
  }
  @PostMapping String create(Authentication a, @RequestParam Long clientId, @RequestParam Long serviceId, @RequestParam String name, @RequestParam int quantity,
      @RequestParam(required=false) BigDecimal approxAmount, @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate,
      @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate) {
    return "redirect:/admin/projects/" + mgr.create(tenant.id(a), clientId, serviceId, name, quantity, approxAmount, startDate, endDate);
  }
  @GetMapping("/{id}") String detail(Authentication a, @PathVariable Long id, Model m) {
    Long b = tenant.id(a); m.addAttribute("p", mgr.get(b, id)); m.addAttribute("tasks", mgr.tasks(b, id)); m.addAttribute("received", payments.received(b, id)); m.addAttribute("title", "Project"); return "project";
  }
  @PostMapping("/{id}") String update(Authentication a, @PathVariable Long id, @RequestParam String name, @RequestParam int quantity, @RequestParam(required=false) BigDecimal approxAmount,
      @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate startDate, @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate endDate) {
    mgr.update(tenant.id(a), id, name, quantity, approxAmount, startDate, endDate); return "redirect:/admin/projects/" + id;
  }
  @PostMapping("/{id}/close") String close(Authentication a, @PathVariable Long id){ mgr.close(tenant.id(a), id); return "redirect:/admin/projects/" + id; }
  @PostMapping("/{id}/reopen") String reopen(Authentication a, @PathVariable Long id){ mgr.reopen(tenant.id(a), id); return "redirect:/admin/projects/" + id; }
}
