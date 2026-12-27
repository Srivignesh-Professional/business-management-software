package com.bms.schedule;
import com.bms.common.Tenant;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/schedules")
public class ScheduleController {
  private static final String D = "yyyy-MM-dd";
  private final ScheduleManager mgr; private final Tenant tenant;
  public ScheduleController(ScheduleManager m, Tenant t){ mgr=m; tenant=t; }
  @GetMapping String list(Authentication a, @RequestParam(defaultValue="false") boolean showDeleted, Model m){ m.addAttribute("items", mgr.list(tenant.id(a), showDeleted)); m.addAttribute("showDeleted", showDeleted); m.addAttribute("title", "Schedules"); return "schedules"; }
  @PostMapping String create(Authentication a, @RequestParam String name, @RequestParam @DateTimeFormat(pattern=D) LocalDate startDate, @RequestParam @DateTimeFormat(pattern=D) LocalDate endDate){ var u = tenant.user(a); mgr.create(u.businessId, u.id, name, startDate, endDate); return "redirect:/admin/schedules"; }
  @PostMapping("/{id}") String update(Authentication a, @PathVariable Long id, @RequestParam String name, @RequestParam @DateTimeFormat(pattern=D) LocalDate startDate, @RequestParam @DateTimeFormat(pattern=D) LocalDate endDate){ mgr.update(tenant.id(a), id, name, startDate, endDate); return "redirect:/admin/schedules"; }
  @PostMapping("/{id}/delete") String delete(Authentication a, @PathVariable Long id, @RequestParam String reason){ var u = tenant.user(a); mgr.delete(u.businessId, u.id, id, reason); return "redirect:/admin/schedules"; }
}
