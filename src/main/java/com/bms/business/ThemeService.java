package com.bms.business;
import org.springframework.stereotype.Service;
/** Per-business colours: primary (fills), secondary (links and small text), tertiary (page background). Validated for readable contrast. */
@Service
public class ThemeService {
  public record Colors(String primary, String secondary, String tertiary) {}
  public record Preset(String name, String hex) {}
  public static final java.util.List<Preset> PRESETS = java.util.List.of(new Preset("Teal","#0F4C4A"),new Preset("Emerald","#146C43"),new Preset("Forest","#2D5A27"),new Preset("Olive","#5C6320"),new Preset("Ocean","#0B6077"),new Preset("Blue","#1D4ED8"),new Preset("Navy","#1E3A5F"),new Preset("Indigo","#4338CA"),new Preset("Lavender","#6F5AA8"),new Preset("Purple","#6B21A8"),new Preset("Plum","#7A2E65"),new Preset("Magenta","#A21C6B"),new Preset("Rose","#B4235A"),new Preset("Red","#B42318"),new Preset("Burgundy","#7A1F35"),new Preset("Coral","#B03A2E"),new Preset("Orange","#B0500B"),new Preset("Amber","#8F5B00"),new Preset("Brown","#7A4526"),new Preset("Slate","#3F4C5C"),new Preset("Dark navy","#0B1F4D"),new Preset("Dark burgundy","#4E0F22"),new Preset("Dark red","#6E0F12"),new Preset("Dark green","#0E3327"),new Preset("Dark purple","#2E1452"),new Preset("Dark slate","#1F2937"));
  public static final String DEFAULT = "#0F4C4A";
  /** Builds the full palette from the one colour the user picked. */
  public static Colors from(String hex) {
    if (PRESETS.stream().noneMatch(x -> x.hex().equalsIgnoreCase(hex))) throw new IllegalArgumentException("Choose a theme from the list.");
    boolean dark = PRESETS.stream().anyMatch(x -> x.hex().equalsIgnoreCase(hex) && x.name().startsWith("Dark "));
    return new Colors(hex, mix(hex, "#000000", .2), dark ? hex : mix("#FFFFFF", hex, .04));
  }
  public static final java.util.List<String> FONTS = java.util.List.of("Inter","Lato","Roboto Condensed","Poppins","Open Sans","Nunito","Merriweather");
  private static final String INK = "#14282B", WHITE = "#FFFFFF";
  public Colors validate(String p, String s, String t) {
    p = hex(p, "Primary"); s = hex(s, "Secondary"); t = hex(t, "Tertiary");
    if (Math.max(contrast(INK, p), contrast(WHITE, p)) < 4.5) throw new IllegalArgumentException("Primary colour is too mid-tone for readable button text. Pick a lighter or darker shade.");
    if (contrast(s, WHITE) < 4.5 || contrast(s, mix(p, WHITE, .86)) < 4.5) throw new IllegalArgumentException("Secondary colour is too light: it is used for links and small text. Pick a darker shade.");
    if (contrast(INK, t) < 7 && contrast(WHITE, t) < 7) throw new IllegalArgumentException("Tertiary colour is too mid-tone for the sidebar. Pick a lighter or darker shade.");
    return new Colors(p, s, t);
  }
  public String css(Colors c) {
    String on = contrast(INK, c.primary()) >= contrast(WHITE, c.primary()) ? INK : WHITE;
    String p = c.primary(), t = c.tertiary();
    boolean dark = contrast(WHITE, t) >= 7;   // a dark tertiary means a dark sidebar with white text
    return ":root{--aqua:" + p + ";--aqua-600:" + mix(p, "#000000", .1) + ";--aqua-tint:" + mix(p, WHITE, .86) + ";--aqua-deep:" + c.secondary() + ";--on-primary:" + on
        + ";--side-bg:" + (dark ? t : mix(WHITE, p, .14)) + ";--side-ink:" + (dark ? WHITE : INK)
        + ";--side-hover:" + (dark ? mix(t, WHITE, .12) : mix(WHITE, p, .24)) + ";--side-active:" + (dark ? mix(t, WHITE, .22) : WHITE)
        + ";--side-active-ink:" + (dark ? WHITE : c.secondary()) + ";--head:" + (dark ? p : mix(WHITE, p, .1)) + ";--head-ink:" + (dark ? WHITE : INK) + "}";
  }
  private String hex(String v, String name) {
    if (v == null || !v.matches("#[0-9A-Fa-f]{6}")) throw new IllegalArgumentException(name + " colour must look like #7BC4C4.");
    return v.toUpperCase();
  }
  private static double lum(String h) {
    double[] c = new double[3];
    for (int i = 0; i < 3; i++) { double v = Integer.parseInt(h.substring(1 + 2 * i, 3 + 2 * i), 16) / 255.0; c[i] = v <= .03928 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4); }
    return .2126 * c[0] + .7152 * c[1] + .0722 * c[2];
  }
  static double contrast(String a, String b) { double x = lum(a), y = lum(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); }
  static String mix(String a, String b, double w) {   // w = share of b
    StringBuilder sb = new StringBuilder("#");
    for (int i = 0; i < 3; i++) { int x = Integer.parseInt(a.substring(1 + 2 * i, 3 + 2 * i), 16), y = Integer.parseInt(b.substring(1 + 2 * i, 3 + 2 * i), 16); sb.append(String.format("%02X", Math.round(x * (1 - w) + y * w))); }
    return sb.toString();
  }
}
