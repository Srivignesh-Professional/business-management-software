package com.bms.auth;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
/** Business codes start at 1001; user numbers start at 10001 per business. Login ID = business code + user number (e.g. 100110001). */
@Component
public class AccountNumbers {
  public record Account(String loginId, int userNo) {}
  private final JdbcTemplate jdbc;
  public AccountNumbers(JdbcTemplate j){ jdbc=j; }
  public int nextBusinessCode(){ return jdbc.queryForObject("select nextval('business_code_seq')", Integer.class); }
  /** Atomic: the UPDATE locks the business row, so two users created at once never get the same number. */
  public Account next(Long businessId) {
    var m = jdbc.queryForMap("update business set next_user_no = next_user_no + 1 where id = ? returning code, next_user_no - 1 as n", businessId);
    int code = ((Number) m.get("code")).intValue(), n = ((Number) m.get("n")).intValue();
    return new Account(code + "" + n, n);
  }
}
