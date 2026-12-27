package com.bms.spending;
import com.bms.common.Tenant;
import com.bms.employee.EmployeeManager;
import com.bms.project.ProjectManager;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller @RequestMapping("/admin/spendings")
public class SpendingController {
  private static final String D = "yyyy-MM-dd";
  private final SpendingManager mgr; private final ProjectManager projects; private final EmployeeManager emps; private final Tenant tenant;
  public SpendingController(SpendingManager m, ProjectManager p, EmployeeManager e, Tenant t){ mgr=m; projects=p; emps=e; tenant=t; }
  @GetMapping String list(Authentication a, @RequestParam(required=false) @DateTimeFormat(pattern=D) LocalDate from, @RequestParam(required=false) @DateTimeFormat(pattern=D) LocalDate to, @RequestParam(required=false) Long projectId, Model m) {
    Long b = tenant.id(a); var ps = projects.list(b);
    mgr.categories(b); /* seeds defaults in a writable transaction first */ m.addAttribute("items", mgr.list(b, from, to, projectId, true)); m.addAttribute("an", mgr.analysis(b, from, to, projectId)); m.addAttribute("categories", mgr.categories(b));
    m.addAttribute("catNames", mgr.categories(b).stream().collect(Collectors.toMap(c -> c.id, c -> c.name))); m.addAttribute("projects", ps);
    m.addAttribute("projectNames", ps.stream().collect(Collectors.toMap(p -> p.id, p -> p.name))); m.addAttribute("names", emps.names(b));
    m.addAttribute("from", from); m.addAttribute("to", to); m.addAttribute("projectId", projectId); m.addAttribute("title", "Spendings"); return "spendings";
  }
  @PostMapping String add(Authentication a, @RequestParam BigDecimal amount, @RequestParam(required=false) @DateTimeFormat(pattern=D) LocalDate date, @RequestParam(defaultValue="") String description,
      @RequestParam(required=false) Long projectId, @RequestParam Long categoryId) {
    var u = tenant.user(a); mgr.add(u.businessId, u.id, amount, date, description, projectId, categoryId); return "redirect:/admin/spendings";
  }
  @PostMapping("/categories") String category(Authentication a, @RequestParam String name){ mgr.addCategory(tenant.id(a), name); return "redirect:/admin/spendings"; }
  @PostMapping("/{id}/void") String voidIt(Authentication a, @PathVariable Long id, @RequestParam String reason){ var u = tenant.user(a); mgr.voidSpending(u.businessId, u.id, id, reason); return "redirect:/admin/spendings"; }

  @GetMapping("/export.csv") ResponseEntity<byte[]> csv(Authentication a, @RequestParam(required=false) @DateTimeFormat(pattern=D) LocalDate from, @RequestParam(required=false) @DateTimeFormat(pattern=D) LocalDate to, @RequestParam(required=false) Long projectId) {
    Long b = tenant.id(a);   // business from the signed-in user only
    var pn = projects.list(b).stream().collect(Collectors.toMap(p -> p.id, p -> p.name)); var cn = mgr.categories(b).stream().collect(Collectors.toMap(c -> c.id, c -> c.name)); var un = emps.names(b);
    var sb = new StringBuilder("\uFEFF").append("date,category,project,description,amount,added by\r\n");
    for (var s : mgr.list(b, from, to, projectId, false))
      sb.append(String.join(",", cell(s.spentOn.toString()), cell(cn.get(s.categoryId)), cell(s.projectId == null ? "Others" : pn.get(s.projectId)), cell(s.description), cell(s.amount.toPlainString()), cell(un.get(s.createdBy)))).append("\r\n");
    return ResponseEntity.ok().contentType(new MediaType("text", "csv", StandardCharsets.UTF_8)).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"spendings.csv\"").body(sb.toString().getBytes(StandardCharsets.UTF_8));
  }
  /** Neutralise spreadsheet formulas, then quote. */
  static String cell(String v) {
    if (v == null) v = "";
    if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
    return "\"" + v.replace("\"", "\"\"") + "\"";
  }
}
