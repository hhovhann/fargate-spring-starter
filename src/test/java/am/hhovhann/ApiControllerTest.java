package am.hhovhann;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

/** Starts the app on a real MySQL 8 in Docker, the same engine as RDS. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class ApiControllerTest {

  @Container @ServiceConnection static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  @Value("${local.server.port}")
  int port;

  RestClient http() {
    return RestClient.create("http://localhost:" + port);
  }

  @Test
  void helloAnswers() {
    Map<String, String> body =
        http()
            .get()
            .uri("/api/hello")
            .retrieve()
            .body(new ParameterizedTypeReference<Map<String, String>>() {});
    assertThat(body).containsKeys("message", "task");
  }

  @Test
  void noteIsSavedAndListed() {
    http()
        .post()
        .uri("/api/notes")
        .body(Map.of("text", "first note"))
        .retrieve()
        .toBodilessEntity();
    List<?> notes = http().get().uri("/api/notes").retrieve().body(List.class);
    assertThat(notes.toString()).contains("first note");
  }

  @Test
  void healthIsUp() {
    String body = http().get().uri("/actuator/health/readiness").retrieve().body(String.class);
    assertThat(body).contains("UP");
  }

  @Test
  void jsonMessageIsSavedAndAcknowledged() {
    Map<?, ?> ack =
        http()
            .post()
            .uri("/api/inbound/json")
            .contentType(MediaType.APPLICATION_JSON)
            .body("{\"eventId\":\"ev-1\"}")
            .retrieve()
            .body(Map.class);
    assertThat(ack.get("status")).isEqualTo("received");
  }

  @Test
  void xmlMessageGetsSoapAck() {
    String ack =
        http()
            .post()
            .uri("/api/inbound/xml")
            .contentType(MediaType.TEXT_XML)
            .body("<Envelope><Body><Event>ev-2</Event></Body></Envelope>")
            .retrieve()
            .body(String.class);
    assertThat(ack).contains("<Status>received</Status>");
  }
}
