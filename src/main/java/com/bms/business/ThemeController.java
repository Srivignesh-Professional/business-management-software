package com.bms.business;
import com.bms.auth.AppUserRepository;
import com.bms.common.Tenant;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

/** /theme.css serves the signed-in user's business colours; /admin/profile lets the Admin change them. */
@Controller
public class ThemeController {
  private final AppUserRepository users; private final BusinessService svc; private final ThemeService theme; private final Tenant tenant;
  public ThemeController(AppUserRepository u, BusinessService s, ThemeService t, Tenant te){ users=u; svc=s; theme=t; tenant=te; }
  @GetMapping(value="/theme.css", produces="text/css") @ResponseBody ResponseEntity<String> css(Authentication a) {
    var u = users.findByLoginId(a.getName()).orElse(null); var b = (u == null || u.businessId == null) ? null : svc.get(u.businessId);
    String css = b == null ? "" : theme.css(new ThemeService.Colors(b.colorPrimary, b.colorSecondary, b.colorTertiary));
    if (b != null) css += "body,button,input,select,textarea{font-family:\"" + b.fontFamily + "\",sans-serif!important;font-style:" + b.fontStyle + "}";
    return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-cache").header("X-Content-Type-Options", "nosniff").body(css);
  }
  @GetMapping("/admin/profile") String profile(Authentication a, Model m) { var u = tenant.user(a); m.addAttribute("u", u); m.addAttribute("b", svc.get(u.businessId)); m.addAttribute("fonts", ThemeService.FONTS); m.addAttribute("themes", ThemeService.PRESETS); m.addAttribute("title", "Profile and theme"); return "admin-profile"; }
  @PostMapping("/admin/profile/font") String font(Authentication a, @RequestParam String font, @RequestParam String style) { svc.updateFont(tenant.id(a), font, style); return "redirect:/admin/profile"; }
  @PostMapping("/admin/profile/theme") String save(Authentication a, @RequestParam(defaultValue=ThemeService.DEFAULT) String theme) {
    var c = ThemeService.from(theme); svc.updateTheme(tenant.id(a), c.primary(), c.secondary(), c.tertiary());
    return "redirect:/admin/profile";
  }
}
