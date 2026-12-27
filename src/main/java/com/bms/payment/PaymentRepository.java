package com.bms.payment;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PaymentRepository extends JpaRepository<Payment, Long> {
  List<Payment> findByBusinessIdOrderByReceivedOnDescIdDesc(Long b);
  Optional<Payment> findByIdAndBusinessId(Long id, Long b);
  @Query("select coalesce(sum(p.amount),0) from Payment p where p.businessId=:b and p.projectId=:pid and p.voidedAt is null and p.status='RECEIVED'")
  BigDecimal received(@Param("b") Long b, @Param("pid") Long projectId);
}
