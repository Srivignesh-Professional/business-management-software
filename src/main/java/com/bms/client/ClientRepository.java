package com.bms.client;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ClientRepository extends JpaRepository<Client, Long> {
  List<Client> findByBusinessIdOrderByName(Long b);
  List<Client> findByBusinessIdAndStatusOrderByName(Long b, String s);
  Optional<Client> findByIdAndBusinessId(Long id, Long b);
}
