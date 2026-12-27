package com.bms.servicecatalog;
import com.bms.common.Tenant;
import com.bms.project.ProjectRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class CatalogServiceManager {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  private final CatalogServiceRepository repo; private final ProjectRepository projects;
  public CatalogServiceManager(CatalogServiceRepository r, ProjectRepository p){ repo=r; projects=p; }
  @Transactional(readOnly=true) public List<CatalogService> list(Long b){ return repo.findByBusinessIdOrderByName(b); }
  @Transactional(readOnly=true) public List<CatalogService> active(Long b){ return repo.findByBusinessIdAndStatusOrderByName(b, "ACTIVE"); }
  public void create(Long b, String name, String desc) {
    if (name.isBlank()) throw new IllegalArgumentException("Name is required.");
    if (repo.existsByBusinessIdAndNameIgnoreCase(b, name.trim())) throw new IllegalArgumentException("A service with this name already exists.");
    var s = new CatalogService(); s.businessId = b; s.name = name.trim(); s.description = desc; repo.save(s);
  }
  public void update(Long b, Long id, String name, String desc) {
    var s = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if (!s.name.equalsIgnoreCase(name.trim()) && repo.existsByBusinessIdAndNameIgnoreCase(b, name.trim())) throw new IllegalArgumentException("A service with this name already exists.");
    s.name = name.trim(); s.description = desc;
  }
  public void setStatus(Long b, Long id, String status) {
    var s = repo.findByIdAndBusinessId(id, b).orElseThrow(Tenant::missing);
    if ("CLOSED".equals(status) && projects.existsByBusinessIdAndServiceIdAndStatus(b, id, "ONGOING")) throw new IllegalStateException("An Ongoing project uses this service.");
    s.status = status.equals("CLOSED") ? "CLOSED" : "ACTIVE"; audit.log(b, "SERVICE_STATUS", "service", id, s.status);
  }
}
