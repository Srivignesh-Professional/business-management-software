package com.bms.payment;
import com.bms.common.*;
import com.bms.project.ProjectRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class PaymentManager {
  private final PaymentRepository repo; private final ProjectRepository projects; private final BizClock clock; private final AuditService audit;
  public PaymentManager(PaymentRepository r, ProjectRepository p, BizClock c, AuditService a){ repo=r; projects=p; clock=c; audit=a; }
  @Transactional(readOnly=true) public List<Payment> list(Long b){ return repo.findByBusinessIdOrderByReceivedOnDescIdDesc(b); }
  public void add(Long b, Long userId, BigDecimal amount, LocalDate date, String desc, Long projectId, boolean pending) {
    if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero.");
    LocalDate today = clock.today(b); if (date == null) date = today;
    if (!pending && date.isAfter(today)) throw new IllegalArgumentException("The date cannot be in the future.");
    if (projectId != null && !"ONGOING".equals(projects.findByIdAndBusinessId(projectId, b).orElseThrow(Tenant::missing).status)) throw new IllegalStateException("The project must be Ongoing.");
    var p = new Payment(); p.businessId = b; p.projectId = projectId; p.amount = amount; p.receivedOn = date; p.description = desc; p.createdBy = userId; p.status = pending ? "PENDING" : "RECEIVED"; repo.save(p);
    audit.log(b, userId, "PAYMENT_ADDED", "payment", p.id, amount.toPlainString());
  }
  public void markReceived(Long b, Long userId, Long id) {
    var p = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (p.voidedAt != null || !"PENDING".equals(p.status)) throw new IllegalStateException("Only a pending payment can be marked received.");
    p.status = "RECEIVED"; p.receivedOn = clock.today(b); audit.log(b, userId, "PAYMENT_RECEIVED", "payment", id, p.amount.toPlainString());
  }
  /** Soft delete: the entry is voided, never edited or removed. */
  public void voidPayment(Long b, Long userId, Long id, String reason) {
    if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required.");
    var p = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (p.voidedAt != null) throw new IllegalStateException("Already voided.");
    p.voidedAt = Instant.now(); p.voidReason = reason.trim(); audit.log(b, userId, "PAYMENT_VOIDED", "payment", id, reason.trim());
  }
}
