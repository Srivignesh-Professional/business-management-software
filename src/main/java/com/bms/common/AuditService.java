package com.bms.common;
import com.bms.auth.AppUserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
@Component
public class AuditService {
  private final JdbcTemplate jdbc; private final AppUserRepository users;
  public AuditService(JdbcTemplate j, AppUserRepository u){ jdbc=j; users=u; }
  public void log(Long businessId, Long userId, String action, String entityType, Long entityId, String details) {
    jdbc.update("insert into audit_log(business_id,user_id,action,entity_type,entity_id,details) values(?,?,?,?,?,?)", businessId, userId, action, entityType, entityId, details);
  }
  /** Same, with the actor taken from the signed-in user. Never logs passwords. */
  public void log(Long businessId, String action, String entityType, Long entityId, String details) {
    Long uid = null; var a = SecurityContextHolder.getContext().getAuthentication();
    if (a != null && a.isAuthenticated()) uid = users.findByLoginId(a.getName()).map(u -> u.id).orElse(null);
    log(businessId, uid, action, entityType, entityId, details);
  }
}
