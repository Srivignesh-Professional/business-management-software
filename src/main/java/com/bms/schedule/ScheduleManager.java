package com.bms.schedule;
import com.bms.common.*;
import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class ScheduleManager {
  private final ScheduleRepository repo; private final AuditService audit;
  public ScheduleManager(ScheduleRepository r, AuditService a){ repo=r; audit=a; }
  @Transactional(readOnly=true) public List<Schedule> list(Long b, boolean showDeleted){ return repo.findByBusinessIdOrderByStartDateDesc(b).stream().filter(s -> showDeleted || s.deletedAt == null).toList(); }
  public void create(Long b, Long userId, String name, LocalDate start, LocalDate end) { check(name, start, end); var s = new Schedule(); s.businessId = b; s.createdBy = userId; s.name = name.trim(); s.startDate = start; s.endDate = end; repo.save(s); }
  public void update(Long b, Long id, String name, LocalDate start, LocalDate end) {
    check(name, start, end); var s = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (s.deletedAt != null) throw new IllegalStateException("A deleted schedule cannot be edited.");
    s.name = name.trim(); s.startDate = start; s.endDate = end;
  }
  public void delete(Long b, Long userId, Long id, String reason) {
    if (reason == null || reason.isBlank()) throw new IllegalArgumentException("A reason is required.");
    var s = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (s.deletedAt != null) throw new IllegalStateException("Already deleted.");
    s.deletedAt = Instant.now(); s.deleteReason = reason.trim(); audit.log(b, userId, "SCHEDULE_DELETED", "schedule", id, reason.trim());
  }
  private void check(String name, LocalDate start, LocalDate end) {
    if (name == null || name.isBlank()) throw new IllegalArgumentException("Name is required.");
    if (start == null || end == null || end.isBefore(start)) throw new IllegalArgumentException("End date must not be before start date.");
  }
}
