package com.bms.auth;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class PasswordController {
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  private final AppUserRepository users; private final PasswordEncoder enc;
  public PasswordController(AppUserRepository u, PasswordEncoder e){ users=u; enc=e; }
  @GetMapping("/change-password") String form() { return "change-password"; }
  @PostMapping("/change-password") @Transactional
  String change(Authentication a, @RequestParam String password, @RequestParam String confirm, Model m) {
    if (password.length() < 10 || !password.equals(confirm)) { m.addAttribute("error", "Use at least 10 characters and enter the same password twice."); return "change-password"; }
    var u = users.findByLoginId(a.getName()).orElseThrow(); u.passwordHash = enc.encode(password); u.mustChangePassword = false; audit.log(u.businessId, u.id, "PASSWORD_CHANGED", "app_user", u.id, null);
    return "redirect:/";
  }
}
