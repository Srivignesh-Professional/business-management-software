package com.bms.dashboard;
import com.bms.business.BusinessRepository;
import com.bms.common.BizClock;
import com.bms.payment.PaymentManager;
import com.bms.project.ProjectManager;
import com.bms.schedule.*;
import com.bms.spending.SpendingManager;
import com.bms.task.*;
import java.math.*;
import java.time.*;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional(readOnly=true)
public class DashboardService {
  public record UpRow(Schedule schedule, String label) {}
  private static final List<String> OPEN = List.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL");
  private final PaymentManager payments; private final SpendingManager spendings; private final ProjectManager projects; private final ScheduleManager schedules;
  private final TaskManager tasks; private final BizClock clock; private final BusinessRepository businesses;
  public DashboardService(PaymentManager p, SpendingManager s, ProjectManager pr, ScheduleManager sc, TaskManager t, BizClock c, BusinessRepository b){ payments=p; spendings=s; projects=pr; schedules=sc; tasks=t; clock=c; businesses=b; }

  /** All figures exclude voided entries and use the business time zone. */
  public Map<String,Object> admin(Long b, String period) {
    LocalDate today = clock.today(b), from = null, to = today, pf = null, pt = null;
    switch (period == null ? "" : period) {
      case "LAST_MONTH" -> { from = today.withDayOfMonth(1).minusMonths(1); to = from.withDayOfMonth(from.lengthOfMonth()); pf = from.minusMonths(1); pt = from.minusDays(1); }
      case "THIS_YEAR" -> { from = today.withDayOfYear(1); pf = from.minusYears(1); pt = from.minusDays(1); }
      case "ALL" -> to = null;
      default -> { period = "THIS_MONTH"; from = today.withDayOfMonth(1); pf = from.minusMonths(1); pt = from.minusDays(1); }
    }
    var m = new HashMap<String,Object>(); BigDecimal inc = income(b, from, to), sp = spent(b, from, to);
    m.put("period", period); m.put("income", inc); m.put("spent", sp); m.put("net", inc.subtract(sp));
    if (pf != null) { m.put("incomeChange", change(inc, income(b, pf, pt))); m.put("spentChange", change(sp, spent(b, pf, pt))); }
    m.put("ongoing", projects.list(b).stream().filter(p -> "ONGOING".equals(p.status)).count());
    var up = new ArrayList<UpRow>();
    for (Schedule s : schedules.list(b, false)) {
      if (s.endDate.isBefore(today) || s.startDate.isAfter(today.plusDays(30))) continue;
      long toStart = ChronoUnit.DAYS.between(today, s.startDate), toEnd = ChronoUnit.DAYS.between(today, s.endDate);
      up.add(new UpRow(s, toStart > 0 ? "Starts in " + toStart + (toStart == 1 ? " day" : " days") : toEnd <= 3 ? "Ends in " + toEnd + (toEnd == 1 ? " day" : " days") : "Running"));
    }
    up.sort(Comparator.comparing(r -> r.schedule().startDate)); m.put("upcoming", up.stream().limit(5).toList());
    var all = tasks.all(b, null);
    var pending = all.stream().filter(t -> "PENDING_APPROVAL".equals(t.status)).toList();
    var overdue = all.stream().filter(t -> OPEN.contains(t.status) && t.dueDate != null && t.dueDate.isBefore(today)).toList();
    m.put("pending", pending.stream().limit(5).toList()); m.put("pendingCount", pending.size()); m.put("overdue", overdue.stream().limit(5).toList()); m.put("overdueCount", overdue.size());
    m.put("taskChart", java.util.stream.Stream.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL", "CLOSED").map(st -> all.stream().filter(t -> st.equals(t.status)).count()).toList().toString());
    m.put("endingSoon", up.stream().filter(r -> r.label().startsWith("Ends")).count());
    StringBuilder labels = new StringBuilder(), i = new StringBuilder(), s = new StringBuilder();   // last 6 months, not tied to the period selector
    for (int k = 5; k >= 0; k--) {
      YearMonth ym = YearMonth.from(today).minusMonths(k); LocalDate a = ym.atDay(1), z = ym.atEndOfMonth(); String sep = k == 5 ? "" : ",";
      labels.append(sep).append('"').append(ym.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH)).append(' ').append(ym.getYear()).append('"');
      i.append(sep).append(income(b, a, z).toPlainString()); s.append(sep).append(spent(b, a, z).toPlainString());
    }
    m.put("chartJson", "{\"labels\":[" + labels + "],\"income\":[" + i + "],\"spent\":[" + s + "]}");
    return m;
  }
  public Map<String,Object> employee(Long b, Long uid) {
    LocalDate today = clock.today(b); var mine = tasks.mine(b, uid, null, null); var m = new HashMap<String,Object>();
    var open = mine.stream().filter(t -> OPEN.contains(t.status)).toList();
    m.put("open", open.size()); m.put("overdue", open.stream().filter(t -> t.dueDate != null && t.dueDate.isBefore(today)).count());
    m.put("rejected", mine.stream().filter(t -> t.rejectedAt != null && "IN_PROGRESS".equals(t.status)).count()); m.put("upNext", open.stream().limit(5).toList()); m.put("today", today);
    long done = mine.stream().filter(t -> "CLOSED".equals(t.status)).count(), total = done + open.size();
    m.put("done", done); m.put("total", total); m.put("percent", total == 0 ? 0 : Math.round(done * 100.0 / total)); return m;
  }
  public Map<String,Object> superAdmin() {
    var all = businesses.findByNameContainingIgnoreCaseOrderByIdDesc(""); var m = new HashMap<String,Object>();
    m.put("total", all.size()); m.put("active", all.stream().filter(x -> "ACTIVE".equals(x.status)).count()); m.put("suspended", all.stream().filter(x -> "SUSPENDED".equals(x.status)).count()); m.put("recent", all.stream().limit(5).toList()); return m;
  }
  private BigDecimal income(Long b, LocalDate from, LocalDate to) {
    return payments.list(b).stream().filter(p -> p.voidedAt == null && "RECEIVED".equals(p.status) && (from == null || !p.receivedOn.isBefore(from)) && (to == null || !p.receivedOn.isAfter(to))).map(p -> p.amount).reduce(BigDecimal.ZERO, BigDecimal::add);
  }
  private BigDecimal spent(Long b, LocalDate from, LocalDate to){ return spendings.list(b, from, to, null, false).stream().map(s -> s.amount).reduce(BigDecimal.ZERO, BigDecimal::add); }
  private String change(BigDecimal cur, BigDecimal prev) {
    if (prev.signum() == 0) return cur.signum() == 0 ? "No change" : "New this period";
    BigDecimal pct = cur.subtract(prev).multiply(BigDecimal.valueOf(100)).divide(prev, 0, RoundingMode.HALF_UP);
    return (pct.signum() >= 0 ? "▲ +" : "▼ −") + pct.abs() + "% vs previous period";
  }
}
