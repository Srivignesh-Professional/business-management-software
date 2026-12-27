package com.bms.payment;
import com.bms.common.Tenant;
import com.bms.employee.EmployeeManager;
import com.bms.project.ProjectManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/payments")
public class PaymentController {
  private final PaymentManager mgr; private final ProjectManager projects; private final EmployeeManager emps; private final Tenant tenant;
  public PaymentController(PaymentManager m, ProjectManager p, EmployeeManager e, Tenant t){ mgr=m; projects=p; emps=e; tenant=t; }
  @GetMapping String list(Authentication a, Model m, @RequestParam(defaultValue="") String status, @RequestParam(defaultValue="all") String range,
      @RequestParam(required=false) @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate from, @RequestParam(required=false) @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate to) {
    Long b = tenant.id(a); var ps = projects.list(b);
    LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")), start = from, end = to;
    if (!range.equals("custom")) {
      end = null;
      start = switch (range) { case "week" -> today.with(java.time.DayOfWeek.MONDAY); case "month" -> today.withDayOfMonth(1); case "quarter" -> today.minusMonths(3); default -> null; };
      if (range.equals("week")) end = start.plusDays(6);
      if (range.equals("month")) end = today.withDayOfMonth(today.lengthOfMonth());
    }
    LocalDate s = start, e = end;
    var items = mgr.list(b).stream().filter(p -> (status.isEmpty() || p.status.equals(status)) && (s == null || !p.receivedOn.isBefore(s)) && (e == null || !p.receivedOn.isAfter(e))).toList();
    m.addAttribute("items", items); m.addAttribute("status", status); m.addAttribute("range", range); m.addAttribute("from", from); m.addAttribute("to", to); m.addAttribute("projects", ps.stream().filter(p -> "ONGOING".equals(p.status)).toList());
    m.addAttribute("projectNames", ps.stream().collect(Collectors.toMap(p -> p.id, p -> p.name))); m.addAttribute("names", emps.names(b)); m.addAttribute("title", "Payments"); return "payments";
  }
  @PostMapping String add(Authentication a, @RequestParam BigDecimal amount, @RequestParam(required=false) @DateTimeFormat(pattern="yyyy-MM-dd") LocalDate date,
      @RequestParam(defaultValue="") String description, @RequestParam(required=false) Long projectId, @RequestParam(defaultValue="RECEIVED") String status) {
    var u = tenant.user(a); mgr.add(u.businessId, u.id, amount, date, description, projectId, "PENDING".equals(status)); return "redirect:/admin/payments";
  }
  @PostMapping("/{id}/received") String received(Authentication a, @PathVariable Long id){ var u = tenant.user(a); mgr.markReceived(u.businessId, u.id, id); return "redirect:/admin/payments"; }
  @PostMapping("/{id}/void") String voidIt(Authentication a, @PathVariable Long id, @RequestParam String reason){ var u = tenant.user(a); mgr.voidPayment(u.businessId, u.id, id, reason); return "redirect:/admin/payments"; }
}
