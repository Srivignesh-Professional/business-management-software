package com.bms;
import static org.junit.jupiter.api.Assertions.*;
import com.bms.business.*;
import com.bms.client.ClientManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Real PostgreSQL via Testcontainers. Extend this class with the other cases from the spec's testing list. */
@SpringBootTest @Testcontainers
class TenantIsolationIT {
  @Container @ServiceConnection static PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17");
  @Autowired BusinessService businesses; @Autowired BusinessRepository repo; @Autowired ClientManager clients;
  @Test void anotherBusinessCannotSeeAClient() throws Exception {
    businesses.create("Alpha", "Ann", "ann@a.test", "", "", null, "#7BC4C4", "#1F6F72", "#F0EEE9"); businesses.create("Beta", "Bob", "bob@b.test", "", "", null, "#7BC4C4", "#1F6F72", "#F0EEE9");
    var all = repo.findAll(); Long a = all.get(0).id, b = all.get(1).id;
    Long clientId = clients.create(a, "Acme", "", "", "", "", null);
    assertNotNull(clients.get(a, clientId));
    assertThrows(ResponseStatusException.class, () -> clients.get(b, clientId));
  }
}
