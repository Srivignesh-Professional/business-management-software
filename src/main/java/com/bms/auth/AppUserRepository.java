package com.bms.auth;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface AppUserRepository extends JpaRepository<AppUser, Long> {
  @Query("select u from AppUser u where upper(u.loginId)=upper(:id)") Optional<AppUser> findByLoginId(@Param("id") String id);
  @Query(value="select status from business where id=:b", nativeQuery=true) String businessStatus(@Param("b") Long businessId);
  java.util.List<AppUser> findByBusinessId(Long b);
  java.util.List<AppUser> findByBusinessIdAndRoleAndDeletedAtIsNullOrderByName(Long b, AppUser.Role r);
  Optional<AppUser> findByIdAndBusinessId(Long id, Long b);
  boolean existsByBusinessIdAndEmailIgnoreCase(Long b, String email);
  boolean existsByBusinessIdAndEmployeeRoleIdAndDeletedAtIsNull(Long b, Long roleId);
  java.util.List<AppUser> findByBusinessIdAndRole(Long businessId, AppUser.Role role);
}
