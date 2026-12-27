package com.bms.project;
import com.bms.client.*;
import com.bms.common.Tenant;
import com.bms.servicecatalog.CatalogServiceRepository;
import com.bms.task.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class ProjectManager {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  private final ProjectRepository projects; private final TaskRepository tasks; private final ClientRepository clients;
  private final CatalogServiceRepository services; private final JdbcTemplate jdbc;
  public ProjectManager(ProjectRepository p, TaskRepository t, ClientRepository c, CatalogServiceRepository s, JdbcTemplate j){ projects=p; tasks=t; clients=c; services=s; jdbc=j; }

  @Transactional(readOnly=true) public List<Project> list(Long b){ return projects.findByBusinessIdOrderByIdDesc(b); }
  @Transactional(readOnly=true) public Project get(Long b, Long id){ return projects.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing); }
  @Transactional(readOnly=true) public List<Task> tasks(Long b, Long id){ return tasks.findByBusinessIdAndProjectIdOrderBySequenceNo(b, id); }

  public Long create(Long b, Long clientId, Long serviceId, String name, int qty, BigDecimal amount, LocalDate start, LocalDate end) {
    var c = clients.findByIdAndBusinessId(clientId, b).orElseThrow(Tenant::missing);
    if (!"ONGOING".equals(c.status)) throw new IllegalStateException("Projects can only be created under Ongoing clients.");
    var s = services.findByIdAndBusinessId(serviceId, b).orElseThrow(Tenant::missing);
    Integer link = jdbc.queryForObject("select count(*) from client_service where client_id=? and service_id=? and business_id=?", Integer.class, clientId, serviceId, b);
    if (link == null || link == 0) throw new IllegalArgumentException("Service type must be one of the client's services.");
    if (!"ACTIVE".equals(s.status)) throw new IllegalArgumentException("That service is closed.");
    validate(name, qty, amount, start, end);
    var p = new Project(); p.businessId = b; p.clientId = clientId; p.serviceId = serviceId; p.name = name.trim(); p.quantity = qty;
    p.approxAmount = amount; p.startDate = start; p.endDate = end; projects.save(p);
    addTasks(p, 1, qty);
    return p.id;
  }
  public void update(Long b, Long id, String name, int qty, BigDecimal amount, LocalDate start, LocalDate end) {
    var p = get(b, id); if (!"ONGOING".equals(p.status)) throw new IllegalStateException("Reopen the project to edit it.");
    validate(name, qty, amount, start, end);
    p.name = name.trim(); p.approxAmount = amount; p.startDate = start; p.endDate = end;
    if (qty > p.quantity) addTasks(p, tasks.maxSeq(b, id) + 1, qty - p.quantity);
    else if (qty < p.quantity) {
      int drop = p.quantity - qty;
      var candidates = tasks.findByBusinessIdAndProjectIdAndAssigneeIdIsNullAndStatusOrderBySequenceNoDesc(b, id, "CREATED");
      if (candidates.size() < drop) throw new IllegalStateException("Not enough unassigned To do tasks to cancel.");
      candidates.stream().limit(drop).forEach(t -> t.status = "CANCELLED");
    }
    p.quantity = qty;
  }
  public void close(Long b, Long id) {
    var p = get(b, id);
    if (tasks.existsByBusinessIdAndProjectIdAndStatusIn(b, id, List.of("CREATED", "ASSIGNED", "IN_PROGRESS", "PENDING_APPROVAL"))) throw new IllegalStateException("The project still has open tasks.");
    p.status = "CLOSED"; p.closedAt = Instant.now(); audit.log(b, "PROJECT_CLOSED", "project", id, p.name);
  }
  public void reopen(Long b, Long id) {
    var p = get(b, id); var c = clients.findByIdAndBusinessId(p.clientId, b).orElseThrow(Tenant::missing);
    if (!"ONGOING".equals(c.status)) throw new IllegalStateException("The client must be Ongoing to reopen this project.");
    p.status = "ONGOING"; p.closedAt = null; audit.log(b, "PROJECT_REOPENED", "project", id, p.name);
  }
  private void validate(String name, int qty, BigDecimal amount, LocalDate start, LocalDate end) {
    if (name == null || name.isBlank()) throw new IllegalArgumentException("Project name is required.");
    if (qty < 1 || qty > 500) throw new IllegalArgumentException("Quantity must be 1 to 500.");
    if (amount != null && amount.signum() <= 0) throw new IllegalArgumentException("Approximate amount must be greater than zero.");
    if (start == null || end == null || end.isBefore(start)) throw new IllegalArgumentException("End date must not be before start date.");
  }
  private void addTasks(Project p, int firstSeq, int count) {
    for (int i = 0; i < count; i++) {
      var t = new Task(); t.businessId = p.businessId; t.projectId = p.id; t.sequenceNo = firstSeq + i;
      t.title = p.name + " - Task " + t.sequenceNo; t.dueDate = p.endDate; tasks.save(t);
    }
  }
}
