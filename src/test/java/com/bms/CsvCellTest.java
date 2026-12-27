package com.bms;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
class CsvCellTest {
  @Test void formulaCellsAreNeutralised() throws Exception {
    Method m = Class.forName("com.bms.spending.SpendingController").getDeclaredMethod("cell", String.class); m.setAccessible(true);
    assertEquals("\"'=SUM(A1)\"", m.invoke(null, "=SUM(A1)"));
    assertEquals("\"'@x\"", m.invoke(null, "@x"));
    assertEquals("\"say \"\"hi\"\"\"", m.invoke(null, "say \"hi\""));
  }
}
