package am.hhovhann;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;
import org.testcontainers.mysql.MySQLContainer;

/** Starts the whole app on a real MySQL in Docker. All test classes share one database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTest {

  @ServiceConnection static final MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  static {
    mysql.start();
  }

  @Value("${local.server.port}")
  private int port;

  protected RestClient http() {
    return RestClient.create("http://localhost:" + port);
  }
}
