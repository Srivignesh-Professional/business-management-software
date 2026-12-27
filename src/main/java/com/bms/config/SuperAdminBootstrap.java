package com.bms.config;
import com.bms.auth.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first SuperAdmin from environment variables, only if none exists. */
@Component
public class SuperAdminBootstrap implements ApplicationRunner {
  private final AppUserRepository repo; private final PasswordEncoder enc;
  @Value("${bms.superadmin.login-id}") String loginId; @Value("${bms.superadmin.name}") String name;
  @Value("${bms.superadmin.email}") String email; @Value("${bms.superadmin.password}") String password;
  public SuperAdminBootstrap(AppUserRepository r, PasswordEncoder e){ repo=r; enc=e; }
  @Override public void run(ApplicationArguments args) {
    boolean exists = repo.findAll().stream().anyMatch(u -> u.role == AppUser.Role.SUPERADMIN);
    if (exists || loginId.isBlank() || password.isBlank()) return;
    var u = new AppUser(); u.loginId = loginId.toUpperCase(); u.name = name; u.email = email;
    u.passwordHash = enc.encode(password); u.role = AppUser.Role.SUPERADMIN; u.mustChangePassword = false;
    repo.save(u);
  }
}
