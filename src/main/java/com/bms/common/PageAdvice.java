package com.bms.common;
import com.bms.auth.AppUserRepository;
import com.bms.business.BusinessRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
/** Gives every page the current page number, a pager query string, and the business name for the sidebar. */
@ControllerAdvice
public class PageAdvice {
  private final AppUserRepository users; private final BusinessRepository businesses;
  public PageAdvice(AppUserRepository u, BusinessRepository b){ users=u; businesses=b; }
  @ModelAttribute("page") int page(HttpServletRequest r){ try { return Math.max(1, Integer.parseInt(r.getParameter("page"))); } catch (Exception e) { return 1; } }
  @ModelAttribute("path") String path(HttpServletRequest r){ return r.getRequestURI(); }
  @ModelAttribute("qs") String qs(HttpServletRequest r) {
    var sb = new StringBuilder();
    r.getParameterMap().forEach((k, v) -> { if (!k.equals("page") && !k.equals("error")) for (String x : v) sb.append(enc(k)).append('=').append(enc(x)).append('&'); });
    return sb.toString();
  }
  @org.springframework.beans.factory.annotation.Autowired com.bms.auth.AppUserRepository logoUsers;
  @org.springframework.beans.factory.annotation.Autowired com.bms.business.BusinessService logoBiz;
  @ModelAttribute("hasLogo") boolean hasLogo(Authentication a) {
    var u = a == null ? null : logoUsers.findByLoginId(a.getName()).orElse(null);
    return u != null && u.businessId != null && logoBiz.get(u.businessId).logoBytes != null;
  }
  @ModelAttribute("bizName") String bizName(Authentication a) {
    if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) return "";
    return users.findByLoginId(a.getName()).filter(u -> u.businessId != null).flatMap(u -> businesses.findById(u.businessId)).map(b -> b.name).orElse("Business Management");
  }
  private static String enc(String s){ return URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
