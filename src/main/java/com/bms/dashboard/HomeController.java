package com.bms.dashboard;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
  @GetMapping("/") String root(Authentication a) {
    return "redirect:" + (has(a, "ROLE_SUPERADMIN") ? "/super" : has(a, "ROLE_ADMIN") ? "/admin" : "/me");
  }
  @GetMapping("/login") String login() { return "login"; }
  private boolean has(Authentication a, String r){ return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals(r)); }
}
