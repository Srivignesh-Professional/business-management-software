package com.bms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import com.bms.common.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
class MoneyTest {
  @Test void indianGrouping() {
    var m = new Money();
    assertEquals("₹1,25,000.00", m.fmt(new BigDecimal("125000")));
    assertEquals("₹999.50", m.fmt(new BigDecimal("999.5")));
    assertEquals("−₹12,34,567.00", m.fmt(new BigDecimal("-1234567")));
  }
}
