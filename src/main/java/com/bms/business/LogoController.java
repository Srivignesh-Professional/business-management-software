package com.bms.business;
import com.bms.auth.AppUserRepository;
import java.time.Duration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/** One route; the business always comes from the signed-in user. With no business logo (or for the SuperAdmin) the product's own logo is served. */
@RestController
public class LogoController {
  private final AppUserRepository users; private final BusinessService svc; private volatile byte[] product;
  public LogoController(AppUserRepository u, BusinessService s){ users=u; svc=s; }
  @GetMapping("/favicon") ResponseEntity<byte[]> favicon(Authentication a) throws Exception {
    var u = a == null ? null : users.findByLoginId(a.getName()).orElse(null);
    var b = (u == null || u.businessId == null) ? null : svc.get(u.businessId);
    boolean own = b != null && b.faviconBytes != null;
    if (!own && product == null) product = new ClassPathResource("static/img/logo.svg").getContentAsByteArray();
    return ResponseEntity.ok().contentType(MediaType.parseMediaType(own ? b.faviconContentType : "image/svg+xml"))
        .cacheControl(CacheControl.noCache()).header("X-Content-Type-Options", "nosniff").body(own ? b.faviconBytes : product);
  }
  @GetMapping("/logo") ResponseEntity<byte[]> logo(Authentication a) throws Exception {
    var u = users.findByLoginId(a.getName()).orElse(null);
    var b = (u == null || u.businessId == null) ? null : svc.get(u.businessId);
    boolean own = b != null && b.logoBytes != null;
    if (!own && product == null) product = new ClassPathResource("static/img/logo.svg").getContentAsByteArray();
    return ResponseEntity.ok().contentType(own ? MediaType.parseMediaType(b.logoContentType) : MediaType.valueOf("image/svg+xml"))
        .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate()).header("X-Content-Type-Options", "nosniff").body(own ? b.logoBytes : product);
  }
}
