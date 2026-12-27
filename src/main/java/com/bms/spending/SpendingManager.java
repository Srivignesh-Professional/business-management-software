package com.bms.spending;
import com.bms.common.*;
import com.bms.payment.*;
import com.bms.project.ProjectRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class SpendingManager {
  public record Analysis(BigDecimal spent, BigDecimal received, Map<String,BigDecimal> byMonth, Map<String,BigDecimal> byCategory, Map<String,BigDecimal> byProject) {}
  private final SpendingRepository repo; private final SpendingCategoryRepository cats; private final PaymentRepository payments; private final ProjectRepository projects; private final BizClock clock; private final AuditService audit;
  public SpendingManager(SpendingRepository r, SpendingCategoryRepository c, PaymentRepository p, ProjectRepository pr, BizClock ck, AuditService a){ repo=r; cats=c; payments=p; projects=pr; clock=ck; audit=a; }

  public List<SpendingCategory> categories(Long b) {
    var l = cats.findByBusinessIdOrderByName(b);
    if (l.isEmpty()) { for (String n : List.of("Salaries", "Software", "Travel", "Office", "Other")) addCategory(b, n); l = cats.findByBusinessIdOrderByName(b); }
    return l;
  }
  public void addCategory(Long b, String name) {
    if (name.isBlank()) throw new IllegalArgumentException("Category name is required.");
    if (cats.existsByBusinessIdAndNameIgnoreCase(b, name.trim())) throw new IllegalArgumentException("That category already exists.");
    var c = new SpendingCategory(); c.businessId = b; c.name = name.trim(); cats.save(c);
  }
  public void add(Long b, Long userId, BigDecimal amount, LocalDate date, String desc, Long projectId, Long categoryId) {
    if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero.");
    cats.findByIdAndBusinessId(categoryId, b).orElseThrow(Tenant::missing);
    if (projectId != null) projects.findByIdAndBusinessId(projectId, b).orElseThrow(Tenant::missing);
    var s = new Spending(); s.businessId = b; s.projectId = projectId; s.categoryId = categoryId; s.amount = amount; s.spentOn = date == null ? clock.today(b) : date; s.description = desc; s.createdBy = userId; repo.save(s);
    audit.log(b, userId, "SPENDING_ADDED", "spending", s.id, amount.toPlainString());
  }
  public void voidSpending(Long b, Long userId, Long id, String reason) {
    if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required.");
    var s = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (s.voidedAt != null) throw new IllegalStateException("Already voided.");
    s.voidedAt = Instant.now(); s.voidReason = reason.trim(); audit.log(b, userId, "SPENDING_VOIDED", "spending", id, reason.trim());
  }
  /** projectFilter: null = all projects, 0 = Others (no project), otherwise that project. */
  @Transactional(readOnly=true) public List<Spending> list(Long b, LocalDate from, LocalDate to, Long projectFilter, boolean includeVoided) {
    return repo.findByBusinessIdOrderBySpentOnDescIdDesc(b).stream().filter(s -> includeVoided || s.voidedAt == null)
        .filter(s -> from == null || !s.spentOn.isBefore(from)).filter(s -> to == null || !s.spentOn.isAfter(to)).filter(s -> matches(s.projectId, projectFilter)).toList();
  }
  @Transactional(readOnly=true) public Analysis analysis(Long b, LocalDate from, LocalDate to, Long pf) {
    var sp = list(b, from, to, pf, false);
    var names = projects.findByBusinessIdOrderByIdDesc(b).stream().collect(Collectors.toMap(p -> p.id, p -> p.name));
    var cn = cats.findByBusinessIdOrderByName(b).stream().collect(Collectors.toMap(c -> c.id, c -> c.name));
    BigDecimal received = payments.findByBusinessIdOrderByReceivedOnDescIdDesc(b).stream().filter(p -> p.voidedAt == null && "RECEIVED".equals(p.status))
        .filter(p -> from == null || !p.receivedOn.isBefore(from)).filter(p -> to == null || !p.receivedOn.isAfter(to)).filter(p -> matches(p.projectId, pf)).map(p -> p.amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    return new Analysis(sp.stream().map(s -> s.amount).reduce(BigDecimal.ZERO, BigDecimal::add), received,
        group(sp, s -> YearMonth.from(s.spentOn).toString(), new TreeMap<>()), group(sp, s -> cn.getOrDefault(s.categoryId, "?"), new TreeMap<>()),
        group(sp, s -> s.projectId == null ? "Others" : names.getOrDefault(s.projectId, "?"), new TreeMap<>()));
  }
  private boolean matches(Long projectId, Long pf){ return pf == null || (pf == 0 ? projectId == null : pf.equals(projectId)); }
  private Map<String,BigDecimal> group(List<Spending> l, Function<Spending,String> key, Map<String,BigDecimal> into) { l.forEach(s -> into.merge(key.apply(s), s.amount, BigDecimal::add)); return into; }
}
