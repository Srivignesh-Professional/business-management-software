package com.bms.servicecatalog;
import com.bms.common.Tenant;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/services")
public class ServiceController {
  private final CatalogServiceManager mgr; private final Tenant tenant;
  public ServiceController(CatalogServiceManager m, Tenant t){ mgr=m; tenant=t; }
  @GetMapping String list(Authentication a, Model m){ m.addAttribute("items", mgr.list(tenant.id(a))); m.addAttribute("title","Services"); return "services"; }
  @PostMapping String create(Authentication a, @RequestParam String name, @RequestParam(defaultValue="") String description){ mgr.create(tenant.id(a), name, description); return "redirect:/admin/services"; }
  @PostMapping("/{id}") String update(Authentication a, @PathVariable Long id, @RequestParam String name, @RequestParam(defaultValue="") String description){ mgr.update(tenant.id(a), id, name, description); return "redirect:/admin/services"; }
  @PostMapping("/{id}/status") String status(Authentication a, @PathVariable Long id, @RequestParam String value){ mgr.setStatus(tenant.id(a), id, value); return "redirect:/admin/services"; }
}
