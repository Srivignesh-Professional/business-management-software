package com.bms.auth;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Security rule 10: re-check user and business status on every request. HTMX gets a full-page redirect. */
public class StatusCheckFilter extends OncePerRequestFilter {
  private final AppUserRepository repo; private final AuthService auth;
  public StatusCheckFilter(AppUserRepository r, AuthService a){ repo=r; auth=a; }
  @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
    Authentication a = SecurityContextHolder.getContext().getAuthentication();
    if (a != null && a.isAuthenticated() && !"anonymousUser".equals(a.getName())) {
      var u = repo.findByLoginId(a.getName());
      if (u.isEmpty() || !auth.isUsable(u.get())) {
        SecurityContextHolder.clearContext();
        var s = req.getSession(false); if (s != null) s.invalidate();
        if ("true".equals(req.getHeader("HX-Request"))) { res.setHeader("HX-Redirect", "/login"); res.setStatus(200); }
        else res.sendRedirect("/login?denied");
        return;
      }
      String path = req.getRequestURI();
      if (u.get().mustChangePassword && !path.startsWith("/change-password") && !path.equals("/logout") && !path.startsWith("/css/")) { res.sendRedirect("/change-password"); return; }
    }
    chain.doFilter(req, res);
  }
}
