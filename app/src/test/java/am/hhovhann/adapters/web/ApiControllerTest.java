package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.ParameterizedTypeReference;

/** The settings of these tests point to no Opera at all. */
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
  void isHealthyAlthoughNoOperaCanBeReached() {
    String body = http().get().uri("/actuator/health/readiness").retrieve().body(String.class);
    assertThat(body).contains("UP");
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"DEMO1", "DEMO2"})
  void aPaymentFailsClearlyWhenOperaIsDown(String hotel) {
    assertThat(send(http(), payment("T-down", hotel, "")).status()).isEqualTo(502);
  }
}
