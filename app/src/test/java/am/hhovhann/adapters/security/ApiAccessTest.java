package am.hhovhann.adapters.security;

import static am.hhovhann.PaymentCalls.payment;
import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/** Who may call what, with the settings the app has in production: no API page. */
@ExtendWith(OutputCaptureExtension.class)
class ApiAccessTest extends IntegrationTest {

  private static final String WRONG = "test-key-nobody";

  @Autowired
  @Qualifier("requestMappingHandlerMapping")
  private RequestMappingHandlerMapping mapping;

  // Good messages, so a call that gets through by mistake is a success and not just another error.
  enum Call {
    BOOKING(HttpMethod.POST, "/opera/onprem/bookings", MediaType.TEXT_XML),
    PAYMENT(HttpMethod.POST, "/api/payments", MediaType.APPLICATION_JSON),
    MESSAGES(HttpMethod.GET, "/api/messages", MediaType.APPLICATION_JSON),
    NUMBERS(HttpMethod.GET, "/actuator/prometheus", MediaType.TEXT_PLAIN);

    private final HttpMethod method;
    private final String path;
    private final MediaType type;

    Call(HttpMethod method, String path, MediaType type) {
      this.method = method;
      this.path = path;
      this.type = type;
    }

    int with(RestClient caller) {
      var request = caller.method(method).uri(path).contentType(type);
      String id = UUID.randomUUID().toString();
      switch (this) {
        case BOOKING ->
            request.body(
                """
                <Envelope><ReservationEvent><EventId>%s</EventId><Type>NEW_RESERVATION</Type>
                <HotelCode>DEMO2</HotelCode><Reference>R-1</Reference></ReservationEvent></Envelope>\
                """
                    .formatted(id));
        case PAYMENT -> request.body(payment(id, "DEMO1", ""));
        case MESSAGES, NUMBERS -> {}
      }
      return request.exchange((sent, answer) -> answer.getStatusCode().value());
    }
  }

  @ParameterizedTest(name = "[{index}] {0} with the key {1} is {2}")
  @CsvSource({
    "BOOKING, " + OPERA + ", 200",
    "BOOKING, " + PAYMENTS + ", 403",
    "BOOKING, " + SUPPORT + ", 403",
    "BOOKING, " + MONITORING + ", 403",
    "BOOKING, " + WRONG + ", 401",
    "PAYMENT, " + OPERA + ", 403",
    "PAYMENT, " + PAYMENTS + ", 202",
    "PAYMENT, " + SUPPORT + ", 403",
    "PAYMENT, " + MONITORING + ", 403",
    "PAYMENT, " + WRONG + ", 401",
    "MESSAGES, " + OPERA + ", 403",
    "MESSAGES, " + PAYMENTS + ", 403",
    "MESSAGES, " + SUPPORT + ", 200",
    "MESSAGES, " + MONITORING + ", 403",
    "MESSAGES, " + WRONG + ", 401",
    "NUMBERS, " + OPERA + ", 403",
    "NUMBERS, " + PAYMENTS + ", 403",
    "NUMBERS, " + SUPPORT + ", 403",
    "NUMBERS, " + MONITORING + ", 200",
    "NUMBERS, " + WRONG + ", 401"
  })
  void everyCallerCanDoOnlyItsOwnWork(Call call, String key, int status) {
    assertThat(call.with(http(key))).isEqualTo(status);
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @CsvSource({"BOOKING", "PAYMENT", "MESSAGES", "NUMBERS"})
  void nothingWorksWithoutAKey(Call call, CapturedOutput output) {
    assertThat(call.with(http())).isEqualTo(401);

    assertThat(output)
        .containsOnlyOnce(
            "AUDIT refused caller=none endpoint=%s %s reason=no valid key"
                .formatted(call.method, call.path))
        .doesNotContain("IN   ");
  }

  @Test
  void anEmptyKeyIsNoKey() {
    assertThat(Call.PAYMENT.with(http(""))).isEqualTo(401);
  }

  @ParameterizedTest(name = "[{index}] {0} with {1}")
  @CsvSource({
    "BOOKING, 835c540b7aa7dd3251d79474d94c7b35b4a20b7ef212b284a86b2d2ed80aad77",
    "PAYMENT, 82497afa97f40c6028c1fccf0ea76593d732079c1348931fbebd67e1919b0d81",
    "MESSAGES, 5bd280ff24bb1d0c55169446f1e3b0d846cd533d7a8107e92fa84096d260b12f"
  })
  void aFingerprintFromTheSettingsIsNotAKey(Call call, String fingerprint) {
    assertThat(call.with(http(fingerprint))).isEqualTo(401);
  }

  // The app really has /actuator/info and /error. Nobody gave them a rule, so they are closed.
  @ParameterizedTest(name = "[{index}] {0} {1}")
  @CsvSource({
    "GET, /actuator/info",
    "GET, /actuator",
    "GET, /error",
    "GET, /",
    "GET, /api/nothing",
    "GET, /api/payments",
    "DELETE, /api/messages",
    "POST, /actuator/health",
    "GET, /swagger-ui.html",
    "GET, /swagger-ui/index.html",
    "GET, /v3/api-docs"
  })
  void whatNobodyOpenedIsClosed(String method, String path) {
    assertThat(status(http(), method, path)).isEqualTo(401);
    assertThat(status(http(SUPPORT), method, path)).isEqualTo(403);
  }

  // Asks the app itself for its endpoints, so a new one is in this test from its first day.
  @Test
  void everyEndpointTheAppHasNeedsAKey() {
    record Endpoint(String method, String path) {}
    List<Endpoint> all =
        mapping.getHandlerMethods().entrySet().stream()
            .filter(one -> one.getValue().getBeanType().getName().startsWith("am.hhovhann"))
            .flatMap(one ->
                one.getKey().getPatternValues().stream()
                    .map(path -> new Endpoint(methodOf(one.getKey()), path)))
            .toList();

    assertThat(all).contains(new Endpoint("POST", "/api/payments")); // The list is not empty.
    assertThat(all)
        .allSatisfy(one -> assertThat(status(http(), one.method(), one.path())).isEqualTo(401));
  }

  private static String methodOf(RequestMappingInfo endpoint) {
    return endpoint.getMethodsCondition().getMethods().stream()
        .findFirst()
        .map(Enum::name)
        .orElse("GET");
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(
      strings = {"/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness"})
  void theLoadBalancerNeedsNoKey(String path) {
    assertThat(status(http(), "GET", path)).isEqualTo(200);
    assertThat(status(http(WRONG), "GET", path)).isEqualTo(200);
  }

  @Test
  void aRefusedCallIsWrittenDownWithoutTheKey(CapturedOutput output) {
    Call.PAYMENT.with(http(WRONG));
    Call.PAYMENT.with(http(SUPPORT));

    assertThat(output)
        .containsOnlyOnce(
            "AUDIT refused caller=unknown endpoint=POST /api/payments reason=no valid key")
        .containsOnlyOnce(
            "AUDIT refused caller=support endpoint=POST /api/payments reason=no permission")
        .doesNotContain(WRONG, SUPPORT, "AUDIT accepted");
  }

  @Test
  void anAddressMadeUpByTheCallerIsNotRepeated(CapturedOutput output) {
    status(http(SUPPORT), "GET", "/api/messages/" + SUPPORT);

    assertThat(output)
        .contains("AUDIT refused caller=support endpoint=(not in the table) reason=no permission")
        .doesNotContain(SUPPORT);
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"/api/payments", "/api/payment%73"})
  void anAcceptedPaymentIsWrittenDownHoweverTheAddressIsWritten(
      String path, CapturedOutput output) {
    int status =
        http(PAYMENTS)
            .post()
            .uri(URI.create(address(path)))
            .contentType(MediaType.APPLICATION_JSON)
            .body(payment(UUID.randomUUID().toString(), "DEMO1", ""))
            .exchange((sent, answer) -> answer.getStatusCode().value());

    assertThat(status).isEqualTo(202);
    assertThat(output)
        .containsOnlyOnce("AUDIT accepted caller=payments endpoint=POST /api/payments")
        .doesNotContain(PAYMENTS);
  }

  @Test
  void aPaymentWithAMistakeIsNotWrittenDownAsAccepted(CapturedOutput output) {
    int status =
        http(PAYMENTS)
            .post()
            .uri("/api/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .body("{}")
            .exchange((sent, answer) -> answer.getStatusCode().value());

    assertThat(status).isEqualTo(400);
    assertThat(output).doesNotContain("AUDIT accepted");
  }

  @Test
  void aRefusalSaysWhatIsMissingAndNothingElse() {
    record Refusal(String header, String body) {}

    Refusal refusal =
        http(WRONG)
            .get()
            .uri("/api/messages")
            .exchange((sent, answer) ->
                new Refusal(
                    answer.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE),
                    answer.bodyTo(String.class)));

    assertThat(refusal.header()).isEqualTo("ApiKey");
    assertThat(refusal.body())
        .contains("Unauthorized")
        .doesNotContain(WRONG, "/api/messages", "Exception", "trace");
  }

  private static int status(RestClient caller, String method, String path) {
    return caller
        .method(HttpMethod.valueOf(method))
        .uri(path)
        .exchange((sent, answer) -> answer.getStatusCode().value());
  }
}
