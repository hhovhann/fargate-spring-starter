package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.card;
import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.IntegrationTest;
import am.hhovhann.PaymentCalls.Answer;
import am.hhovhann.application.PaymentForwarding;
import am.hhovhann.fakeopera.FakeOperaPayments;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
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

/** What we take about the card, what the hotel sees of it, and that its number never gets in. */
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class PaymentCardTest extends IntegrationTest {

  private static final String CARD = "4111111111111111";

  private static FakeOperaPayments opera;

  @Autowired private PaymentForwarding forwarding;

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

  // The details go through the database, because only saved payments are sent.
  @ParameterizedTest(name = "[{index}] {0}, {1} {2} is on the bill as {3}")
  @CsvSource({
    "DEMO1, VISA, , Va A12345",
    "DEMO1, VISA, 1234, Va 1234 A12345",
    "DEMO1, MASTERCARD, 0042, Mc 0042 A12345",
    "DEMO1, AMEX, 1234, Ax 1234 A12345",
    "DEMO2, VISA, , VISA A12345",
    "DEMO2, VISA, 0042, VISA **** 0042 A12345"
  })
  void theHotelSeesTheCard(String hotel, String type, String lastFour, String onTheBill) {
    String card = lastFour == null ? card(type, "A12345") : card(type, "A12345", lastFour);

    assertThat(send(http(PAYMENTS), payment(transactionId, hotel, card)).status()).isEqualTo(202);
    forwarding.sendDue();

    assertThat(posted()).singleElement().asString().contains(" " + onTheBill + " ");
  }

  @Test
  void theConsoleShowsOnlyTheLastFourDigitsOfTheCard(CapturedOutput output) {
    send(http(PAYMENTS), payment(transactionId, "DEMO1", card("VISA", "A12345", "1234")));
    forwarding.sendDue();

    assertThat(output)
        .contains("IN   PAY   payment", "card=VISA **** 1234 approval=A12345 result=POSTED");
  }

  @ParameterizedTest(name = "[{index}] approval {0}, last four {1}")
  @CsvSource({"B99999, 1234", "A12345, 9999"})
  void refusesTheSamePaymentWithAnotherCard(String approvalCode, String lastFour) {
    send(http(PAYMENTS), payment(transactionId, "DEMO1", card("VISA", "A12345", "1234")));
    String other = card("VISA", approvalCode, lastFour);

    assertThat(send(http(PAYMENTS), payment(transactionId, "DEMO1", other)))
        .extracting(Answer::status)
        .isEqualTo(409);
  }

  @ParameterizedTest(name = "[{index}] a card number as {0}")
  @CsvSource({"approvalCode, " + CARD + ", 1234", "lastFour, A12345, " + CARD})
  void saysWhichCardDetailIsWrongAndNeverRepeatsIt(
      String wrong, String approvalCode, String lastFour, CapturedOutput output) {
    String card = card("VISA", approvalCode, lastFour);
    Answer answer = send(http(PAYMENTS), payment(transactionId, "DEMO1", card));

    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.body()).contains("card." + wrong).doesNotContain(CARD);
    assertThat(output).doesNotContain(CARD, "IN   PAY");
    assertThat(isStoredAnywhere(CARD)).isFalse();
  }

  // 15 digits are an Amex. A hotel has to be one of ours, so that is refused in any case.
  @ParameterizedTest(name = "[{index}] {0} is {1}")
  @CsvSource({
    "transactionId, 4111111111111111",
    "transactionId, T-4111111111111111-1",
    "transactionId, 4111 1111 1111 1111",
    "transactionId, 378282246310005",
    "transactionId, 3782-822463-10005",
    "reservation, 4111111111111111",
    "reservation, R/4111-1111-1111-1111",
    "hotel, 4111111111111111"
  })
  void refusesAnIdThatLooksLikeACardNumber(String field, String id, CapturedOutput output) {
    String json =
        payment(transactionId, "DEMO1", "")
            .replaceFirst("\"" + field + "\":\"[^\"]*\"", "\"" + field + "\":\"" + id + "\"");
    Answer answer = send(http(PAYMENTS), json);

    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.body()).contains("'" + field + "'").doesNotContain(id);
    assertThat(output).contains("request refused field=" + field).doesNotContain(id, "IN   PAY");
    assertThat(isStoredAnywhere(id)).isFalse();
  }

  // The first is a UUID that has only digits by chance: it must not be refused one day in a year.
  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(
      strings = {"11111111-1111-4111-8111-111111111111", "123456789012", "20261220-101530"})
  void takesALongIdThatIsNoCardNumber(String id) {
    assertThat(send(http(PAYMENTS), payment(id, "DEMO1", "")).status()).isEqualTo(202);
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

  private List<String> posted() {
    return opera.posted().stream().filter(line -> line.endsWith(transactionId)).toList();
  }
}
