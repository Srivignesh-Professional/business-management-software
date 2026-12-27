package com.bms.schedule;
import com.bms.common.*;
import com.bms.task.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** Phase 7. Admin sees task due dates and schedules; an employee sees only their own task due dates (no schedules). JSON is built by hand to avoid extra dependencies. */
@Controller
public class CalendarController {
  private static final List<String> OPEN = List.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL");
  private final TaskManager tasks; private final ScheduleManager schedules; private final BizClock clock; private final Tenant tenant;
  public CalendarController(TaskManager t, ScheduleManager s, BizClock c, Tenant te){ tasks=t; schedules=s; clock=c; tenant=te; }

  @GetMapping("/admin/calendar") String admin(Model m){ m.addAttribute("admin", true); m.addAttribute("events", "/admin/calendar/events"); m.addAttribute("title", "Calendar"); return "calendar"; }
  @GetMapping("/me/calendar") String me(Model m){ m.addAttribute("admin", false); m.addAttribute("events", "/me/calendar/events"); m.addAttribute("title", "Calendar"); return "calendar"; }

  @GetMapping(value="/admin/calendar/events", produces="application/json") @ResponseBody
  String adminEvents(Authentication a) {
    Long b = tenant.id(a); LocalDate today = clock.today(b); var out = new ArrayList<String>();
    for (Task t : tasks.all(b, null)) taskEvent(t, "/admin/tasks/", today, out);
    for (Schedule s : schedules.list(b, false))
      out.add("{\"title\":\"Schedule: " + j(s.name) + "\",\"start\":\"" + s.startDate + "\",\"end\":\"" + s.endDate.plusDays(1) + "\",\"allDay\":true,\"url\":\"/admin/schedules\",\"classNames\":[\"ev-sched\"]}");
    return "[" + String.join(",", out) + "]";
  }
  @GetMapping(value="/me/calendar/events", produces="application/json") @ResponseBody
  String myEvents(Authentication a) {
    var u = tenant.user(a); LocalDate today = clock.today(u.businessId); var out = new ArrayList<String>();
    for (Task t : tasks.mine(u.businessId, u.id, null, null)) taskEvent(t, "/me/tasks/", today, out);
    return "[" + String.join(",", out) + "]";
  }
  private void taskEvent(Task t, String base, LocalDate today, List<String> out) {
    if (t.dueDate == null || "CANCELLED".equals(t.status)) return;
    boolean late = OPEN.contains(t.status) && t.dueDate.isBefore(today);
    out.add("{\"title\":\"" + (late ? "⚠ Overdue: " : "") + j(t.title) + "\",\"start\":\"" + t.dueDate + "\",\"allDay\":true,\"url\":\"" + base + t.id + "\",\"classNames\":[\"ev-task\"" + (late ? ",\"ev-overdue\"" : "") + "]}");
  }
  private static String j(String s){ return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ").replace("<", "\\u003c"); }
}
