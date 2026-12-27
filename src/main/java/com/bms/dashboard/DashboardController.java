package com.bms.dashboard;
import com.bms.common.Tenant;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class DashboardController {
  private final DashboardService svc; private final Tenant tenant;
  public DashboardController(DashboardService s, Tenant t){ svc=s; tenant=t; }
  @GetMapping("/admin") String admin(Authentication a, @RequestParam(required=false) String period, Model m) { m.addAllAttributes(svc.admin(tenant.id(a), period)); m.addAttribute("title", "Dashboard"); return "admin-dashboard"; }
  @GetMapping("/me") String employee(Authentication a, Model m) { var u = tenant.user(a); m.addAllAttributes(svc.employee(u.businessId, u.id)); m.addAttribute("title", "Dashboard"); return "employee-dashboard"; }
  @GetMapping("/super") String superAdmin(Model m) { m.addAllAttributes(svc.superAdmin()); m.addAttribute("title", "Dashboard"); return "super-dashboard"; }
}
