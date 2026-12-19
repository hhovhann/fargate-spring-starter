package am.hhovhann;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;

/** What the monitoring reads. If it is wrong, the page is green while nothing works. */
class NumbersTest extends IntegrationTest {

  private static final String BOOKINGS = "bookings_received_total{source=\"OXI\"}";
  private static final String REFUSED = "calls_refused_total";
  private static final String WAITING = "payments{state=\"PENDING\"}";
  private static final String FAILED = "payments{state=\"FAILED\"}";

  // Words of the query language, and the two numbers Prometheus makes itself.
  private static final Set<String> NOT_OURS =
      Set.of("sum", "max", "increase", "vector", "absent", "or", "by", "up", "ALERTS");

  private final String transactionId = UUID.randomUUID().toString();

  @Test
  void everythingThatHappensIsCounted() {
    double bookings = number(BOOKINGS);
    double refused = number(REFUSED);
    double waiting = number(WAITING);

    sendBooking("R-COUNTED");
    send(http(PAYMENTS), payment(transactionId, "DEMO1", ""));
    send(http("test-key-nobody"), payment(transactionId, "DEMO1", ""));

    assertThat(number(BOOKINGS)).isEqualTo(bookings + 1);
    assertThat(number(WAITING)).isEqualTo(waiting + 1);
    assertThat(number(REFUSED)).isEqualTo(refused + 1);
  }

  // Changed behind the back of the app, as after a restart or by another copy.
  @Test
  void aFailedPaymentIsCountedWhereItIsSaved() {
    double failed = number(FAILED);
    send(http(PAYMENTS), payment(transactionId, "DEMO1", ""));

    jdbc.sql("update payment set state = 'FAILED' where transaction_id = ?")
        .param(transactionId)
        .update();

    assertThat(number(FAILED)).isEqualTo(failed + 1);
  }

  @Test
  void theNumbersHoldNothingPrivate() {
    sendBooking("R-PRIVATE");
    send(http(PAYMENTS), payment(transactionId, "DEMO1", ""));

    assertThat(numbers())
        .doesNotContain("DEMO1", "DEMO2", "R-PRIVATE", "R-1001", transactionId, "test-key");
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"alarms.yml", "page.json"})
  void everyNumberThatIsWatchedExists(String file) throws IOException {
    String text = Files.readString(Path.of("..", "monitoring", file));
    Set<String> watched =
        Pattern.compile("\"?expr\"?: (.*)")
            .matcher(text)
            .results()
            .map(found -> found.group(1).replaceAll("\\{[^}]*}|\\[[^]]*]|by \\([^)]*\\)", ""))
            .flatMap(query -> Pattern.compile("[A-Za-z_]{2,}").matcher(query).results())
            .map(MatchResult::group)
            .filter(word -> !NOT_OURS.contains(word))
            .collect(Collectors.toSet());

    assertThat(watched).contains("opera_cloud_connected", "payments");
    assertThat(numbers().lines().map(line -> line.split("[{ ]")[0])).containsAll(watched);
  }

  private void sendBooking(String reservation) {
    http(OPERA)
        .post()
        .uri("/opera/onprem/bookings")
        .contentType(MediaType.TEXT_XML)
        .body(
            """
            <Envelope><ReservationEvent><EventId>%s</EventId><Type>NEW_RESERVATION</Type>
            <HotelCode>DEMO2</HotelCode><Reference>%s</Reference></ReservationEvent></Envelope>\
            """
                .formatted(UUID.randomUUID(), reservation))
        .retrieve()
        .toBodilessEntity();
  }

  private String numbers() {
    return http(MONITORING).get().uri("/actuator/prometheus").retrieve().body(String.class);
  }

  private double number(String name) {
    return numbers()
        .lines()
        .filter(line -> line.startsWith(name + " "))
        .mapToDouble(line -> Double.parseDouble(line.substring(name.length() + 1)))
        .findFirst()
        .orElseThrow();
  }
}
