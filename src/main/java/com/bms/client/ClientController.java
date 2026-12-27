package com.bms.client;
import com.bms.common.Tenant;
import com.bms.servicecatalog.CatalogServiceManager;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/clients")
public class ClientController {
  private final ClientManager mgr; private final CatalogServiceManager services; private final Tenant tenant;
  public ClientController(ClientManager m, CatalogServiceManager s, Tenant t){ mgr=m; services=s; tenant=t; }
  @GetMapping String list(Authentication a, Model m){ Long b = tenant.id(a); m.addAttribute("items", mgr.list(b)); m.addAttribute("services", services.active(b)); m.addAttribute("title","Clients"); return "clients"; }
  @PostMapping String create(Authentication a, @RequestParam String name, @RequestParam(defaultValue="") String contactName, @RequestParam(defaultValue="") String phone,
      @RequestParam(defaultValue="") String email, @RequestParam(defaultValue="") String notes, @RequestParam(required=false) List<Long> serviceIds, @RequestParam(defaultValue="ONGOING") String status) {
    return "redirect:/admin/clients/" + mgr.create(tenant.id(a), name, contactName, phone, email, notes, serviceIds, status);
  }
  @GetMapping("/{id}") String detail(Authentication a, @PathVariable Long id, Model m) {
    Long b = tenant.id(a); m.addAttribute("c", mgr.get(b, id)); m.addAttribute("have", mgr.serviceIds(b, id));
    m.addAttribute("services", services.list(b)); m.addAttribute("projects", mgr.projectsOf(b, id)); m.addAttribute("title", "Client"); return "client";
  }
  @PostMapping("/{id}/status") String status(Authentication a, @PathVariable Long id, @RequestParam String value){ mgr.setStatus(tenant.id(a), id, value); return "redirect:/admin/clients/" + id; }
  @PostMapping("/{id}/services") String svc(Authentication a, @PathVariable Long id, @RequestParam(required=false) List<Long> serviceIds){ mgr.setServices(tenant.id(a), id, serviceIds); return "redirect:/admin/clients/" + id; }
}
