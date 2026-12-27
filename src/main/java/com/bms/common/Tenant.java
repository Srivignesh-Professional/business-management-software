package com.bms.common;
import com.bms.auth.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
/** business_id always comes from the signed-in user, never from the request. */
@Component
public class Tenant {
  private final AppUserRepository users;
  public Tenant(AppUserRepository u){ users=u; }
  public Long id(Authentication a){ var u = users.findByLoginId(a.getName()).orElseThrow(Tenant::missing); if (u.businessId == null) throw missing(); return u.businessId; }
  public com.bms.auth.AppUser user(Authentication a){ return users.findByLoginId(a.getName()).orElseThrow(Tenant::missing); }
  public static ResponseStatusException missing(){ return new ResponseStatusException(HttpStatus.NOT_FOUND); }
}
