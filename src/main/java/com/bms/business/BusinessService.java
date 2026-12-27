package com.bms.business;
import com.bms.auth.*;
import java.security.SecureRandom;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BusinessService {
  public record Credentials(String loginId, String password) {}
  public record Row(Business business, AppUser admin) {}
  private static final String PW = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
  private final SecureRandom rnd = new SecureRandom();
  @org.springframework.beans.factory.annotation.Autowired com.bms.common.AuditService audit;
  @org.springframework.beans.factory.annotation.Autowired ThemeService theme;
  @org.springframework.beans.factory.annotation.Autowired com.bms.auth.AccountNumbers numbers;
  private final BusinessRepository businesses; private final AppUserRepository users;
  private final LoginIdGenerator ids; private final PasswordEncoder enc; private final LogoService logos;
  public BusinessService(BusinessRepository b, AppUserRepository u, LoginIdGenerator i, PasswordEncoder e, LogoService l){ businesses=b; users=u; ids=i; enc=e; logos=l; }

  @Transactional(readOnly=true)
  public List<Row> list(String q) {
    return businesses.findByNameContainingIgnoreCaseOrderByIdDesc(q == null ? "" : q).stream()
        .map(b -> new Row(b, users.findByBusinessIdAndRole(b.id, AppUser.Role.ADMIN).stream().findFirst().orElse(null))).toList();
  }
  /** Business + first Admin in one transaction. Credentials are returned once and never stored in clear. */
  @Transactional
  public Credentials create(String name, String adminName, String email, String currency, String tz, MultipartFile logo, String cp, String cs, String ct) throws java.io.IOException {
    var b = new Business(); b.name = name.trim(); var col = theme.validate(cp, cs, ct); b.colorPrimary = col.primary(); b.colorSecondary = col.secondary(); b.colorTertiary = col.tertiary(); b.code = numbers.nextBusinessCode();
    /* Only INR is supported for now: the currency argument is ignored. */
    if (!tz.isBlank()) { java.time.ZoneId.of(tz.trim()); b.timeZone = tz.trim(); }
    if (logo != null && !logo.isEmpty()) setLogo(b, logo);
    businesses.save(b);
    var a = new AppUser(); a.businessId = b.id; a.role = AppUser.Role.ADMIN; a.name = adminName.trim(); a.email = email.trim();
    var acc = numbers.next(b.id); a.loginId = acc.loginId(); a.userNo = acc.userNo(); String pw = tempPassword(); a.passwordHash = enc.encode(pw);
    users.save(a); audit.log(b.id, "BUSINESS_CREATED", "business", b.id, b.name);
    return new Credentials(a.loginId, pw);
  }
  @Transactional public void setBusinessStatus(Long id, String v) {
    if (!List.of("ACTIVE","SUSPENDED").contains(v)) throw new IllegalArgumentException("Bad status");
    businesses.findById(id).orElseThrow().status = v; audit.log(id, "BUSINESS_STATUS", "business", id, v);
  }
  @Transactional public void setAdminStatus(Long businessId, String v) {
    var s = AppUser.Status.valueOf(v); if (s == AppUser.Status.INACTIVE) throw new IllegalArgumentException("Bad status");
    users.findByBusinessIdAndRole(businessId, AppUser.Role.ADMIN).forEach(u -> u.status = s); audit.log(businessId, "ADMIN_STATUS", "app_user", null, v);
  }
  @Transactional public Credentials resetAdminPassword(Long businessId) {
    var u = users.findByBusinessIdAndRole(businessId, AppUser.Role.ADMIN).stream().findFirst().orElseThrow();
    String pw = tempPassword(); u.passwordHash = enc.encode(pw); u.mustChangePassword = true; u.failedAttempts = 0; u.lockedUntil = null; audit.log(businessId, "ADMIN_PASSWORD_RESET", "app_user", u.id, u.loginId);
    return new Credentials(u.loginId, pw);
  }
  @Transactional public void replaceLogo(Long id, MultipartFile f) throws java.io.IOException { setLogo(businesses.findById(id).orElseThrow(), f); audit.log(id, "LOGO_REPLACED", "business", id, null); }
  @Transactional public void removeLogo(Long id) { var b = businesses.findById(id).orElseThrow(); b.logoBytes = null; b.logoContentType = null; audit.log(id, "LOGO_REMOVED", "business", id, null); }
  @Transactional(readOnly=true) public Business get(Long id) { return businesses.findById(id).orElse(null); }
  @Transactional public void updateTheme(Long id, String p, String s, String t) {
    var c = theme.validate(p, s, t); var b = businesses.findById(id).orElseThrow(); b.colorPrimary = c.primary(); b.colorSecondary = c.secondary(); b.colorTertiary = c.tertiary();
    audit.log(id, "THEME_CHANGED", "business", id, c.primary() + " " + c.secondary() + " " + c.tertiary());
  }
  @Transactional public void updateFont(Long id, String font, String style) {
    if (!ThemeService.FONTS.contains(font) || !(style.equals("normal") || style.equals("italic"))) throw new IllegalArgumentException("Choose a font from the list.");
    var b = businesses.findById(id).orElseThrow(); b.fontFamily = font; b.fontStyle = style; audit.log(id, "FONT_CHANGED", "business", id, font + " " + style);
  }
  @Transactional public void replaceFavicon(Long id, MultipartFile f) throws java.io.IOException {
    var l = logos.process(f); var b = businesses.findById(id).orElseThrow(); b.faviconBytes = l.bytes(); b.faviconContentType = l.type(); audit.log(id, "FAVICON_REPLACED", "business", id, null);
  }
  @Transactional public void removeFavicon(Long id) { var b = businesses.findById(id).orElseThrow(); b.faviconBytes = null; b.faviconContentType = null; audit.log(id, "FAVICON_REMOVED", "business", id, null); }
  private void setLogo(Business b, MultipartFile f) throws java.io.IOException { var l = logos.process(f); b.logoBytes = l.bytes(); b.logoContentType = l.type(); }
  private String uniqueLoginId() { String id; do { id = ids.next(); } while (users.findByLoginId(id).isPresent()); return id; }
  private String tempPassword() { var sb = new StringBuilder(); for (int i = 0; i < 12; i++) sb.append(PW.charAt(rnd.nextInt(PW.length()))); return sb.toString(); }
}
