package am.hhovhann.adapters.security;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The same app with the page switched on, as in the demo. */
@TestPropertySource(properties = "app.api-page=true")
class ApiPageTest extends IntegrationTest {

  @Test
  void opensWithoutAKey() {
    String page =
        http()
            .get()
            .uri("/swagger-ui.html")
            .exchange((sent, answer) -> answer.getHeaders().getLocation().getPath());

    assertThat(page).isEqualTo("/swagger-ui/index.html");
    assertThat(http().get().uri(page).retrieve().body(String.class)).contains("Swagger UI");
  }

  @ParameterizedTest(name = "[{index}] {1} {0} takes {2}")
  @CsvSource(
      delimiter = '|',
      value = {
        "/api/payments | post | transactionId, hotel, reservation, amount, currency",
        "/opera/onprem/bookings | post | ReservationEvent, EventId, Type, HotelCode, Reference",
        "/api/messages | get | receivedAt, type, id, hotel, reservation, state"
      })
  void showsEveryEndpointWithItsFields(String path, String method, String fields) {
    JsonNode description = description();

    assertThat(description.path("paths").path(path).has(method)).isTrue();
    assertThat(description.path("components").path("schemas").toString())
        .contains(fields.split(", "));
  }

  @Test
  void asksForTheKeyInTheRightHeader() {
    JsonNode scheme = description().path("components").path("securitySchemes").path("key");

    assertThat(scheme.path("in").asString()).isEqualTo("header");
    assertThat(scheme.path("name").asString()).isEqualTo("X-Api-Key");
  }

  @ParameterizedTest(name = "[{index}] {0} {1}")
  @CsvSource({"POST, /api/payments", "POST, /opera/onprem/bookings", "GET, /api/messages"})
  void callsFromThePageStillNeedAKey(String method, String path) {
    int status =
        http()
            .method(HttpMethod.valueOf(method))
            .uri(path)
            .exchange((sent, answer) -> answer.getStatusCode().value());

    assertThat(status).isEqualTo(401);
  }

  private JsonNode description() {
    String json = http().get().uri("/v3/api-docs").retrieve().body(String.class);
    return JsonMapper.shared().readTree(json);
  }
}
