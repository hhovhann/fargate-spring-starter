package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.IntegrationTest;
import am.hhovhann.PaymentCalls.Answer;
import am.hhovhann.fakeopera.FakeOperaPayments;
import am.hhovhann.fakeopera.FakeOperaPayments.Mood;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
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

  private final String transactionId = UUID.randomUUID().toString();

  @DynamicPropertySource
  static void useTheFake(DynamicPropertyRegistry settings) throws IOException {
    opera = new FakeOperaPayments(0).start();
    String address = "http://localhost:" + opera.port();
    settings.add("app.payments-out.cloud-url", () -> address);
    settings.add("app.payments-out.onprem-url", () -> address + "/ows");
  }

  @AfterEach
  void calmDown() {
    opera.behave(Mood.NORMAL);
  }

  @ParameterizedTest(name = "[{index}] {0} uses {1}")
  @CsvSource({"DEMO1, OHIP, OHIP DEMO1 R-1001 120.00 EUR", "DEMO2, OWS, OWS DEMO2 R-1001 120.00"})
  void goesToTheOperaOfTheHotel(String hotel, String through, String bill, CapturedOutput output) {
    Answer answer = send(http(), payment(transactionId, hotel, ""));

    assertThat(answer).isEqualTo(new Answer(202, "{\"result\":\"POSTED\"}"));
    assertThat(posted()).containsExactly(bill + " " + transactionId);
    String details = "payment hotel=" + hotel + " reservation=R-1001 amount=120.00 EUR";
    assertThat(output)
        .containsOnlyOnce("IN   PAY   " + details)
        .containsOnlyOnce("OUT  %-5s %s result=POSTED".formatted(through, details));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @CsvSource({"DEMO1", "DEMO2"})
  void thesamePaymentTwiceIsOnTheBillOnce(String hotel) {
    String json = payment(transactionId, hotel, "");

    assertThat(send(http(), json).body()).contains("\"POSTED\"");
    assertThat(send(http(), json)).isEqualTo(new Answer(202, "{\"result\":\"ALREADY_POSTED\"}"));

    assertThat(posted()).hasSize(1);
  }

  static Stream<Named<String>> cardData() {
    return Stream.of(
        named("card number", ",\"cardNumber\":\"" + CARD + "\""),
        named("CVV", ",\"cvv\":\"" + CARD + "\""),
        named("inside another field", ",\"card\":{\"number\":\"" + CARD + "\"}"),
        named("as the name of a field", ",\"" + CARD + "\":1"),
        named("fake line as a name", ",\"x\\nOUT  OHIP  " + CARD + "\":1"));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("cardData")
  void refusesCardDataAndNeverRepeatsIt(String field, CapturedOutput output) {
    Answer answer = send(http(), payment(transactionId, "DEMO1", field));

    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.body()).contains("is not accepted").doesNotContain(CARD);
    assertThat(output).contains("request refused field=").doesNotContain(CARD, "IN   PAY");
    assertThat(posted()).isEmpty();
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
        named("line break in a value", good.replace("R-1001", "R-1\\nOUT  OHIP  fake")));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("badPayments")
  void refusesABadPaymentBeforeAnythingIsSent(String json, CapturedOutput output) {
    assertThat(send(http(), json).status()).isEqualTo(400);

    assertThat(output).doesNotContain("IN   PAY", "OUT  ");
  }

  @ParameterizedTest(name = "[{index}] {0} when Opera is {1}")
  @CsvSource({"DEMO1, REFUSES", "DEMO1, SLOW", "DEMO2, REFUSES", "DEMO2, SLOW"})
  void tellsThePaymentSystemThatItFailed(String hotel, Mood mood, CapturedOutput output) {
    opera.behave(mood);

    Answer answer = send(http(), payment(transactionId, hotel, ""));

    assertThat(answer).isEqualTo(new Answer(502, "{\"result\":\"FAILED\"}"));
    assertThat(output).contains("result=FAILED");
  }

  private List<String> posted() {
    return opera.posted().stream().filter(line -> line.endsWith(transactionId)).toList();
  }
}
