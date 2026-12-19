package am.hhovhann.adapters.web;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

class ApiControllerTest extends IntegrationTest {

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
  void isHealthyAlthoughOperaCloudCannotBeReached() {
    String body = http().get().uri("/actuator/health/readiness").retrieve().body(String.class);
    assertThat(body).contains("UP");
  }
}
