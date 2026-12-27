package com.bms.task;
import com.bms.auth.*;
import com.bms.common.Tenant;
import com.bms.project.ProjectRepository;
import java.time.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** All task status transitions live here (spec: transitions are enforced in services). */
@Service @Transactional
public class TaskManager {
  private static final List<String> OPEN = List.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL");
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  private final TaskRepository tasks; private final TaskCommentRepository comments; private final ProjectRepository projects; private final AppUserRepository users; private final JdbcTemplate jdbc;
  public TaskManager(TaskRepository t, TaskCommentRepository c, ProjectRepository p, AppUserRepository u, JdbcTemplate j){ tasks=t; comments=c; projects=p; users=u; jdbc=j; }

  @Transactional(readOnly=true) public List<Task> all(Long b, String status){ return tasks.findByBusinessIdOrderByDueDate(b).stream().filter(t -> status == null || status.isBlank() || t.status.equals(status)).toList(); }
  @Transactional(readOnly=true) public List<Task> mine(Long b, Long uid, String status, LocalDate dueBy) {
    return tasks.findByBusinessIdAndAssigneeIdOrderByDueDate(b, uid).stream().filter(t -> status == null || status.isBlank() || t.status.equals(status)).filter(t -> dueBy == null || (t.dueDate != null && !t.dueDate.isAfter(dueBy))).toList();
  }
  @Transactional(readOnly=true) public Task get(Long b, Long id){ return tasks.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing); }
  @Transactional(readOnly=true) public Task getMine(Long b, Long uid, Long id){ var t = get(b, id); if (!uid.equals(t.assigneeId)) throw Tenant.missing(); return t; }
  @Transactional(readOnly=true) public List<TaskComment> comments(Long b, Long id){ return comments.findByBusinessIdAndTaskIdOrderById(b, id); }

  @Transactional(readOnly=true) public List<AppUser> admins(Long b){ return users.findByBusinessIdAndRole(b, AppUser.Role.ADMIN).stream().filter(u -> u.status == AppUser.Status.ACTIVE && u.deletedAt == null).toList(); }

  public void create(Long b, Long projectId, String title, String desc, String priority, LocalDate due, Long assigneeId) {
    var p = projects.findByIdAndBusinessId(projectId, b).orElseThrow(Tenant::missing);
    if (!"ONGOING".equals(p.status)) throw new IllegalStateException("The project is closed.");
    if (title.isBlank()) throw new IllegalArgumentException("Title is required.");
    var t = new Task(); t.businessId = b; t.projectId = projectId; t.title = title.trim(); t.description = desc; t.dueDate = due; t.priority = prio(priority);
    t.sequenceNo = tasks.maxSeq(b, projectId) + 1; tasks.save(t);
    if (assigneeId != null) assign(b, t.id, assigneeId);
  }
  public void edit(Long b, Long id, String title, String desc, String priority, LocalDate due) {
    var t = open(get(b, id)); if (title.isBlank()) throw new IllegalArgumentException("Title is required.");
    t.title = title.trim(); t.description = desc; t.priority = prio(priority); t.dueDate = due;
  }
  public void assign(Long b, Long id, Long empId) {
    var t = open(get(b, id)); var u = users.findByIdAndBusinessId(empId, b).orElseThrow(Tenant::missing);
    if ((u.role != AppUser.Role.EMPLOYEE && u.role != AppUser.Role.ADMIN) || u.status != AppUser.Status.ACTIVE || u.deletedAt != null) throw new IllegalArgumentException("Choose an active employee or admin.");
    if (u.role == AppUser.Role.EMPLOYEE) {   // admins can take any project's task
      Integer n = jdbc.queryForObject("select count(*) from project_member where project_id=? and user_id=? and business_id=?", Integer.class, t.projectId, empId, b);
      if (n == null || n == 0) throw new IllegalArgumentException("Only employees assigned to the project can be given its tasks.");
    }
    t.assigneeId = empId; t.assignedAt = Instant.now(); if ("CREATED".equals(t.status)) t.status = "ASSIGNED";   // other statuses are kept
  }
  public void start(Long b, Long uid, Long id){ var t = getMine(b, uid, id); need(t, "ASSIGNED"); t.status = "IN_PROGRESS"; }
  public void submit(Long b, Long uid, Long id) {
    var t = getMine(b, uid, id); need(t, "IN_PROGRESS"); t.status = "PENDING_APPROVAL"; t.submittedBy = uid; t.submittedAt = Instant.now(); t.rejectedAt = null;
  }
  public void approve(Long b, Long adminId, Long id){ var t = get(b, id); need(t, "PENDING_APPROVAL"); t.status = "CLOSED"; t.approvedBy = adminId; t.approvedAt = Instant.now(); audit.log(b, "TASK_APPROVED", "task", id, t.title); }
  public void reject(Long b, Long adminId, Long id, String comment) {
    var t = get(b, id); need(t, "PENDING_APPROVAL");
    if (comment == null || comment.isBlank()) throw new IllegalArgumentException("A comment is required to reject a task.");
    t.status = "IN_PROGRESS"; t.rejectedAt = Instant.now(); addComment(b, adminId, id, "Rejected: " + comment.trim()); audit.log(b, "TASK_REJECTED", "task", id, comment.trim());
  }
  public void close(Long b, Long adminId, Long id){ var t = open(get(b, id)); t.status = "CLOSED"; t.approvedBy = adminId; t.approvedAt = Instant.now(); audit.log(b, "TASK_CLOSED", "task", id, t.title); }
  public void cancel(Long b, Long id){ open(get(b, id)).status = "CANCELLED"; audit.log(b, "TASK_CANCELLED", "task", id, null); }
  public void addComment(Long b, Long authorId, Long taskId, String body) {
    if (body == null || body.isBlank()) throw new IllegalArgumentException("Comment is empty.");
    var c = new TaskComment(); c.businessId = b; c.taskId = taskId; c.authorId = authorId; c.body = body.trim(); comments.save(c);
  }
  public static java.util.Map<Long,String> assignedOn(java.util.List<Task> l, java.time.ZoneId z) {
    var f = java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", java.util.Locale.ENGLISH); var m = new java.util.HashMap<Long,String>();
    for (Task t : l) if (t.assignedAt != null) m.put(t.id, f.format(t.assignedAt.atZone(z))); return m;
  }
  private Task open(Task t){ if (!OPEN.contains(t.status)) throw new IllegalStateException("Closed and cancelled tasks cannot change."); return t; }
  private void need(Task t, String s){ if (!t.status.equals(s)) throw new IllegalStateException("This action is not allowed while the task is " + t.status + "."); }
  private String prio(String p){ if (!List.of("LOW", "NORMAL", "HIGH").contains(p)) throw new IllegalArgumentException("Bad priority."); return p; }
}
