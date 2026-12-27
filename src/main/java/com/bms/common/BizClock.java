package com.bms.common;
import com.bms.business.BusinessRepository;
import java.time.*;
import org.springframework.stereotype.Component;
/** "Today" in the business's own time zone. */
@Component
public class BizClock {
  private final BusinessRepository businesses;
  public BizClock(BusinessRepository b){ businesses=b; }
  public ZoneId zone(Long b){ return ZoneId.of(businesses.findById(b).orElseThrow(Tenant::missing).timeZone); }
  public LocalDate today(Long businessId){ return LocalDate.now(ZoneId.of(businesses.findById(businessId).orElseThrow(Tenant::missing).timeZone)); }
}
