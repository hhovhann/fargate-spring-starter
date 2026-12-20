package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.IntegrationTest;
import am.hhovhann.PaymentCalls.Answer;
import am.hhovhann.Together;
import am.hhovhann.application.PaymentForwarding;
import am.hhovhann.core.PaymentStore;
import am.hhovhann.fakeopera.FakeOperaPayments;
import am.hhovhann.fakeopera.FakeOperaPayments.Mood;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class PaymentApiTest extends IntegrationTest {

  private static final String CARD = "4111111111111111";

  private static FakeOperaPayments opera;

  @Autowired private PaymentForwarding forwarding;
  @Autowired private PaymentStore store;

  private final String transactionId = UUID.randomUUID().toString();

  @DynamicPropertySource
  static void useTheFake(DynamicPropertyRegistry settings) throws IOException {
    opera = new FakeOperaPayments(0, "test-kiosk", "test-user", "test-password").start();
    String address = "http://localhost:" + opera.port();
    settings.add("app.payments-out.cloud-url", () -> address);
    settings.add("app.payments-out.onprem-url", () -> address + "/ows");
  }

  // All tests share one database. A payment somebody left waiting would be sent here as well.
  @BeforeEach
  void startWithoutWaitingPayments() {
    jdbc.sql("delete from payment where state = 'PENDING'").update();
  }

  @AfterEach
  void calmDown() {
    opera.behave(Mood.NORMAL);
  }

  @ParameterizedTest(name = "[{index}] {0} uses {1}")
  @CsvSource({"DEMO1, OHIP, OHIP DEMO1 R-1001 120.00 EUR", "DEMO2, OWS, OWS DEMO2 R-1001 120.00"})
  void goesToTheOperaOfTheHotel(String hotel, String through, String bill, CapturedOutput output) {
    assertThat(send(http(PAYMENTS), payment(transactionId, hotel, "")))
        .isEqualTo(new Answer(202, "{\"transactionId\":\"" + transactionId + "\"}"));
    forwarding.sendDue();

    assertThat(posted()).containsExactly(bill + " " + transactionId);
    String details = "payment hotel=" + hotel + " reservation=R-1001 amount=120.00 EUR";
    assertThat(output)
        .containsOnlyOnce("IN   PAY   " + details)
        .containsOnlyOnce("OUT  %-5s %s result=POSTED attempt=1".formatted(through, details));
  }

  // The details go through the database, because only saved payments are sent.
  @ParameterizedTest(name = "[{index}] {0}, {1} is on the bill as {2}")
  @CsvSource({
    "DEMO1, VISA, Va A12345",
    "DEMO1, MASTERCARD, Mc A12345",
    "DEMO1, AMEX, Ax A12345",
    "DEMO2, VISA, VISA A12345"
  })
  void theHotelSeesTheCard(String hotel, String type, String onTheBill, CapturedOutput output) {
    assertThat(send(http(PAYMENTS), payment(transactionId, hotel, card(type, "A12345"))).status())
        .isEqualTo(202);
    forwarding.sendDue();

    assertThat(posted()).singleElement().asString().contains(" " + onTheBill + " ");
    assertThat(output).contains("card=" + type + " approval=A12345 result=POSTED");
  }

  @Test
  void refusesTheSamePaymentWithAnotherApproval() {
    send(http(PAYMENTS), payment(transactionId, "DEMO1", card("VISA", "A12345")));

    assertThat(send(http(PAYMENTS), payment(transactionId, "DEMO1", card("VISA", "B99999"))))
        .extracting(Answer::status)
        .isEqualTo(409);
  }

  @Test
  void saysWhichCardDetailIsWrongAndNeverRepeatsIt(CapturedOutput output) {
    Answer answer = send(http(PAYMENTS), payment(transactionId, "DEMO1", card("VISA", CARD)));

    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.body()).contains("card.approvalCode").doesNotContain(CARD);
    assertThat(output).doesNotContain(CARD, "IN   PAY");
    assertThat(isStoredAnywhere(CARD)).isFalse();
  }

  private static String card(String type, String approvalCode) {
    return ",\"card\":{\"type\":\"%s\",\"approvalCode\":\"%s\"}".formatted(type, approvalCode);
  }

  @Test
  void theSamePaymentAtTheSameMomentIsSentOnce(CapturedOutput output) throws Exception {
    String json = payment(transactionId, "DEMO1", "");

    assertThat(Together.run(8, () -> send(http(PAYMENTS), json).status())).containsOnly(202);
    forwarding.sendDue();
    assertThat(send(http(PAYMENTS), json).status()).isEqualTo(202);
    forwarding.sendDue();

    assertThat(attempts()).isEqualTo(1);
    assertThat(output).containsOnlyOnce("IN   PAY");
  }

  @ParameterizedTest(name = "[{index}] {0} becomes {1}")
  @CsvSource({"120.00, 120.01", "EUR, USD", "R-1001, R-1002", "DEMO1, DEMO2"})
  void refusesAnotherPaymentWithTheSameId(String old, String changed) {
    String json = payment(transactionId, "DEMO1", "");
    send(http(PAYMENTS), json);

    assertThat(send(http(PAYMENTS), json.replace(old, changed)).status()).isEqualTo(409);

    forwarding.sendDue();
    assertThat(posted()).containsExactly("OHIP DEMO1 R-1001 120.00 EUR " + transactionId);
  }

  @ParameterizedTest(name = "[{index}] {0} when Opera is {1}")
  @CsvSource({"DEMO1, REFUSES", "DEMO1, SLOW", "DEMO2, REFUSES", "DEMO2, SLOW"})
  void triesAgainUntilOperaTakesIt(String hotel, Mood mood, CapturedOutput output) {
    send(http(PAYMENTS), payment(transactionId, hotel, ""));
    opera.behaveOnce(mood);

    sendUntilStateIs("POSTED");

    assertThat(output).contains("result=FAILED attempt=1");
    // A slow Opera may have taken the first attempt after all: still one line on the bill.
    assertThat(posted()).hasSize(1);
  }

  @Test
  void givesUpAfterTheConfiguredAttemptsAndStaysVisible(CapturedOutput output) {
    send(http(PAYMENTS), payment(transactionId, "DEMO1", ""));
    opera.behave(Mood.REFUSES);
    sendUntilStateIs("FAILED");
    opera.behave(Mood.NORMAL);
    forwarding.sendDue();

    assertThat(posted()).isEmpty();
    assertThat(output).contains("attempt=3", "payment given up").doesNotContain("attempt=4");
    String messages = http(SUPPORT).get().uri("/api/messages").retrieve().body(String.class);
    assertThat(messages).contains(transactionId, "FAILED");
  }

  @Test
  void isSentAgainWhenACopyDiedWhileSending() {
    send(http(PAYMENTS), payment(transactionId, "DEMO1", ""));
    store.claimDue(Duration.ofMillis(100)); // This copy never reports a result.

    sendUntilStateIs("POSTED");

    assertThat(posted()).hasSize(1);
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"DEMO1", "DEMO2"})
  void isOnTheBillOnceWhenACopyDiedAfterOperaTookIt(String hotel, CapturedOutput output) {
    send(http(PAYMENTS), payment(transactionId, hotel, ""));
    forwarding.sendDue();
    jdbc.sql(
            "update payment set state = 'PENDING', next_attempt_at = now(6) where transaction_id = ?")
        .param(transactionId)
        .update();

    sendUntilStateIs("POSTED");

    assertThat(attempts()).isEqualTo(2);
    assertThat(posted()).hasSize(1);
    assertThat(output).contains("result=ALREADY_POSTED attempt=2");
  }

  @Test
  void twoCopiesNeverSendTheSamePayment() throws Exception {
    for (int i = 0; i < 20; i++) {
      send(http(PAYMENTS), payment(transactionId + "-" + i, "DEMO1", ""));
    }

    Together.run(
        4,
        () -> {
          forwarding.sendDue();
          return null;
        });

    assertThat(opera.attempts().stream().filter(id -> id.startsWith(transactionId)))
        .hasSize(20)
        .doesNotHaveDuplicates();
  }

  static Stream<Named<String>> cardData() {
    return Stream.of(
        named("card number", ",\"cardNumber\":\"" + CARD + "\""),
        named("CVV", ",\"cvv\":\"" + CARD + "\""),
        named("inside another field", ",\"card\":{\"number\":\"" + CARD + "\"}"),
        named(
            "next to good details",
            card("VISA", "A1").replace("}", ",\"number\":\"" + CARD + "\"}")),
        named("as the name of a field", ",\"" + CARD + "\":1"),
        named("fake line as a name", ",\"x\\nOUT  OHIP  " + CARD + "\":1"));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("cardData")
  void refusesCardDataAndNeverRepeatsIt(String field, CapturedOutput output) {
    Answer answer = send(http(PAYMENTS), payment(transactionId, "DEMO1", field));

    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.body())
        .containsAnyOf("is not accepted", "is missing or not allowed")
        .doesNotContain(CARD);
    assertThat(output).contains("request refused field=").doesNotContain(CARD, "IN   PAY");
    assertThat(isStoredAnywhere(CARD)).isFalse();
  }

  static Stream<Named<String>> badPayments() {
    String good = payment("T-1", "DEMO1", "");
    return Stream.of(
        named("empty", ""),
        named("not JSON", "T-1"),
        named("no fields", "{}"),
        named("no transaction id", good.replace("\"T-1\"", "null")),
        named("unknown hotel", good.replace("DEMO1", "DEMO9")),
        named("zero amount", good.replace("120.00", "0")),
        named("too many decimals", good.replace("120.00", "120.001")),
        named("amount is text", good.replace("120.00", "\"a lot\"")),
        named("unknown currency", good.replace("EUR", "EURO")),
        named("XML in a value", good.replace("R-1001", "R-1</Reference>")),
        named("path in a value", good.replace("R-1001", "../../R-1")),
        named("unknown card", payment("T-1", "DEMO1", card("SHOE", "A12345"))),
        named("card without an approval", payment("T-1", "DEMO1", ",\"card\":{\"type\":\"VISA\"}")),
        named("line break in a value", good.replace("R-1001", "R-1\\nOUT  OHIP  fake")));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("badPayments")
  void refusesABadPaymentBeforeAnythingIsSent(String json, CapturedOutput output) {
    assertThat(send(http(PAYMENTS), json).status()).isEqualTo(400);

    assertThat(output).doesNotContain("IN   PAY", "OUT  ");
  }

  private void sendUntilStateIs(String expected) {
    await()
        .until(() -> {
          forwarding.sendDue();
          return jdbc.sql("select state from payment where transaction_id = ?")
              .param(transactionId)
              .query(String.class)
              .single()
              .equals(expected);
        });
  }

  private long attempts() {
    return opera.attempts().stream().filter(transactionId::equals).count();
  }

  private List<String> posted() {
    return opera.posted().stream().filter(line -> line.endsWith(transactionId)).toList();
  }
}
