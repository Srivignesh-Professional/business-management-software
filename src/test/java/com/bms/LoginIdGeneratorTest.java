package com.bms;
import static org.junit.jupiter.api.Assertions.*;
import com.bms.auth.LoginIdGenerator;
import org.junit.jupiter.api.Test;
class LoginIdGeneratorTest {
  @Test void formatIsEightCharsWithoutAmbiguousLetters() {
    var g = new LoginIdGenerator();
    for (int i = 0; i < 2000; i++) assertTrue(g.next().matches("[A-HJKMNP-Z2-9]{8}"));
  }
}
