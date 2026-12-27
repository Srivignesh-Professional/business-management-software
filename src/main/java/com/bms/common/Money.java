package com.bms.common;
import java.math.*;
import org.springframework.stereotype.Component;
/** Indian digit grouping, e.g. ₹1,25,000.00 (INR is the default currency). */
@Component("money")
public class Money {
  public String fmt(BigDecimal v) {
    if (v == null) v = BigDecimal.ZERO;
    String[] p = v.abs().setScale(2, RoundingMode.HALF_UP).toPlainString().split("\\.");
    String i = p[0], out;
    if (i.length() <= 3) out = i;
    else { String head = i.substring(0, i.length() - 3), tail = i.substring(i.length() - 3); var sb = new StringBuilder();
      for (int k = 0; k < head.length(); k++) { if (k > 0 && (head.length() - k) % 2 == 0) sb.append(','); sb.append(head.charAt(k)); } out = sb + "," + tail; }
    return (v.signum() < 0 ? "−" : "") + "₹" + out + "." + p[1];
  }
}
