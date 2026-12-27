package com.bms.auth;
import java.security.SecureRandom;
import org.springframework.stereotype.Component;
/** 8 chars from A-Z and 2-9 without I, L, O. Uniqueness is enforced by the caller via the repository. */
@Component
public class LoginIdGenerator {
  private static final String CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
  private final SecureRandom rnd = new SecureRandom();
  private static final String PW = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
  public String tempPassword(){ var sb=new StringBuilder(); for(int i=0;i<12;i++) sb.append(PW.charAt(rnd.nextInt(PW.length()))); return sb.toString(); }
  public String next(){ var sb=new StringBuilder(8); for(int i=0;i<8;i++) sb.append(CHARS.charAt(rnd.nextInt(CHARS.length()))); return sb.toString(); }
}
