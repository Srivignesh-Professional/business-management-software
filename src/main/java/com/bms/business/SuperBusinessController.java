package com.bms.business;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller @RequestMapping("/super/businesses")
public class SuperBusinessController {
  private final BusinessService svc;
  public SuperBusinessController(BusinessService s){ svc=s; }

  @GetMapping String list(@RequestParam(required=false) String q, Model m) {
    m.addAttribute("rows", svc.list(q)); m.addAttribute("q", q); m.addAttribute("fonts", ThemeService.FONTS); m.addAttribute("themes", ThemeService.PRESETS); m.addAttribute("title", "Businesses"); return "businesses";
  }
  @PostMapping String create(@RequestParam String name, @RequestParam String adminName, @RequestParam String adminEmail,
      @RequestParam(defaultValue="INR") String currency, @RequestParam(defaultValue="Asia/Kolkata") String timeZone,
      @RequestParam(required=false) MultipartFile logo, @RequestParam(defaultValue=ThemeService.DEFAULT) String theme, Model m, RedirectAttributes ra) throws Exception {
    try { var c = ThemeService.from(theme); m.addAttribute("creds", svc.create(name, adminName, adminEmail, currency, timeZone, logo, c.primary(), c.secondary(), c.tertiary())); m.addAttribute("title", "Business created"); return "credentials"; }
    catch (IllegalArgumentException | java.time.DateTimeException e) { ra.addFlashAttribute("error", e.getMessage()); return "redirect:/super/businesses"; }
  }
  @PostMapping("/{id}/status") String status(@PathVariable Long id, @RequestParam String value) { svc.setBusinessStatus(id, value); return "redirect:/super/businesses"; }
  @PostMapping("/{id}/admin-status") String adminStatus(@PathVariable Long id, @RequestParam String value) { svc.setAdminStatus(id, value); return "redirect:/super/businesses"; }
  @PostMapping("/{id}/reset-password") String reset(@PathVariable Long id, Model m) { m.addAttribute("creds", svc.resetAdminPassword(id)); m.addAttribute("title", "Password reset"); return "credentials"; }
  @PostMapping("/{id}/logo") String logo(@PathVariable Long id, @RequestParam MultipartFile logo, RedirectAttributes ra) throws Exception {
    try { svc.replaceLogo(id, logo); } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", e.getMessage()); }
    return "redirect:/super/businesses";
  }
  @PostMapping("/{id}/font") String font(@PathVariable Long id, @RequestParam String font, @RequestParam String style) { svc.updateFont(id, font, style); return "redirect:/super/businesses"; }
  @PostMapping("/{id}/favicon") String favicon(@PathVariable Long id, @RequestParam MultipartFile favicon, RedirectAttributes ra) throws Exception {
    try { svc.replaceFavicon(id, favicon); } catch (IllegalArgumentException e) { ra.addFlashAttribute("error", "Favicon not saved. Use a PNG or JPEG of 1 MB or less."); }
    return "redirect:/super/businesses";
  }
  @PostMapping("/{id}/favicon/remove") String removeFavicon(@PathVariable Long id) { svc.removeFavicon(id); return "redirect:/super/businesses"; }
  @PostMapping("/{id}/logo/remove") String removeLogo(@PathVariable Long id) { svc.removeLogo(id); return "redirect:/super/businesses"; }
}
