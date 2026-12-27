package com.bms.auth;
import java.time.*;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.*;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Loads users by Login ID and applies the 5-failures / 15-minute lockout. */
@Service
public class AuthService implements UserDetailsService {
  private final AppUserRepository repo;
  public AuthService(AppUserRepository repo){ this.repo=repo; }

  @Override @Transactional(readOnly=true)
  public UserDetails loadUserByUsername(String loginId) {
    AppUser u = repo.findByLoginId(loginId).orElseThrow(() -> new UsernameNotFoundException("bad credentials"));
    boolean locked = u.lockedUntil != null && u.lockedUntil.isAfter(Instant.now());
    return User.withUsername(u.loginId).password(u.passwordHash)
        .authorities(AuthorityUtils.createAuthorityList("ROLE_" + u.role.name()))
        .accountLocked(locked).disabled(!isUsable(u)).build();
  }
  /** Active user, not deleted, and (for business users) an Active business. */
  public boolean isUsable(AppUser u) {
    if (u.status != AppUser.Status.ACTIVE || u.deletedAt != null) return false;
    return u.businessId == null || "ACTIVE".equals(repo.businessStatus(u.businessId));
  }
  @EventListener @Transactional
  public void onFailure(AuthenticationFailureBadCredentialsEvent e) {
    repo.findByLoginId(e.getAuthentication().getName()).ifPresent(u -> {
      if (++u.failedAttempts >= 5) { u.lockedUntil = Instant.now().plus(Duration.ofMinutes(15)); u.failedAttempts = 0; }
    });
  }
  @EventListener @Transactional
  public void onSuccess(AuthenticationSuccessEvent e) {
    repo.findByLoginId(e.getAuthentication().getName()).ifPresent(u -> { u.failedAttempts = 0; u.lockedUntil = null; });
  }
}
