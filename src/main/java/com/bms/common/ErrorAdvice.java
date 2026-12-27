package com.bms.common;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.*;
/** Rule violations come back to the same page with a readable message. */
@ControllerAdvice
public class ErrorAdvice {
  @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
  String bad(Exception e, HttpServletRequest r) {
    String ref = r.getHeader("Referer"); String base = ref == null ? "/admin/projects" : ref.split("\\?")[0];
    return "redirect:" + base + "?error=" + URLEncoder.encode(String.valueOf(e.getMessage()), StandardCharsets.UTF_8);
  }
}
