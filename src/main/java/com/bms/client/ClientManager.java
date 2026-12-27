package com.bms.client;
import com.bms.common.Tenant;
import com.bms.project.ProjectRepository;
import com.bms.servicecatalog.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class ClientManager {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  private static final Map<String, Set<String>> ALLOWED = Map.of("PENDING", Set.of("ONGOING", "CLOSED"), "ONGOING", Set.of("CLOSED"), "CLOSED", Set.of("ONGOING"));
  private final ClientRepository repo; private final ProjectRepository projects; private final CatalogServiceRepository services; private final JdbcTemplate jdbc;
  public ClientManager(ClientRepository r, ProjectRepository p, CatalogServiceRepository s, JdbcTemplate j){ repo=r; projects=p; services=s; jdbc=j; }

  @Transactional(readOnly=true) public List<Client> list(Long b){ return repo.findByBusinessIdOrderByName(b); }
  @Transactional(readOnly=true) public List<Client> ongoing(Long b){ return repo.findByBusinessIdAndStatusOrderByName(b, "ONGOING"); }
  @Transactional(readOnly=true) public Map<Long, String> names(Long b){ return list(b).stream().collect(Collectors.toMap(c -> c.id, c -> c.name)); }
  @Transactional(readOnly=true) public Client get(Long b, Long id){ return repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing); }
  @Transactional(readOnly=true) public Set<Long> serviceIds(Long b, Long id){
    return new HashSet<>(jdbc.queryForList("select service_id from client_service where client_id=? and business_id=?", Long.class, id, b)); }
  @Transactional(readOnly=true) public List<com.bms.project.Project> projectsOf(Long b, Long id){ return projects.findByBusinessIdAndClientIdOrderByIdDesc(b, id); }

  public Long create(Long b, String name, String contact, String phone, String email, String notes, List<Long> serviceIds, String status) {
    if (name.isBlank()) throw new IllegalArgumentException("Name is required.");
    var c = new Client(); c.businessId = b; c.status = "PENDING".equals(status) ? "PENDING" : "ONGOING"; c.name = name.trim(); c.contactName = contact; c.phone = phone; c.email = email; c.notes = notes; repo.save(c);
    setServices(b, c.id, serviceIds); return c.id;
  }
  public void setStatus(Long b, Long id, String to) {
    var c = get(b, id);
    if (!ALLOWED.getOrDefault(c.status, Set.of()).contains(to)) throw new IllegalStateException("Cannot change status from " + c.status + " to " + to + ".");
    if ("CLOSED".equals(to) && projects.existsByBusinessIdAndClientIdAndStatus(b, id, "ONGOING")) throw new IllegalStateException("The client has Ongoing projects.");
    c.status = to; audit.log(b, "CLIENT_STATUS", "client", id, to);
  }
  public void setServices(Long b, Long id, List<Long> wanted) {
    get(b, id); Set<Long> want = wanted == null ? Set.of() : new HashSet<>(wanted); Set<Long> have = serviceIds(b, id);
    for (Long s : have) if (!want.contains(s)) {
      if (projects.existsByBusinessIdAndClientIdAndServiceIdAndStatus(b, id, s, "ONGOING")) throw new IllegalStateException("An Ongoing project of this client uses that service.");
      jdbc.update("delete from client_service where client_id=? and service_id=? and business_id=?", id, s, b);
    }
    for (Long s : want) if (!have.contains(s)) {
      var svc = services.findByIdAndBusinessId(s, b).orElseThrow(Tenant::missing);
      if (!"ACTIVE".equals(svc.status)) throw new IllegalArgumentException("Only Active services can be added.");
      jdbc.update("insert into client_service(client_id,service_id,business_id) values(?,?,?)", id, s, b);
    }
  }
}
