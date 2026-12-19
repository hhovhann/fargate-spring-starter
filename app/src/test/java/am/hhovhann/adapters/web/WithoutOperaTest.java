package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The settings of these tests point to no Opera at all. */
class WithoutOperaTest extends IntegrationTest {

  @Test
  void isHealthy() {
    String body = http().get().uri("/actuator/health/readiness").retrieve().body(String.class);
    assertThat(body).contains("UP");
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"DEMO1", "DEMO2"})
  void takesAPaymentAndKeepsIt(String hotel) {
    String transactionId = UUID.randomUUID().toString();

    assertThat(send(http(PAYMENTS), payment(transactionId, hotel, "")).status()).isEqualTo(202);

    String messages = http(SUPPORT).get().uri("/api/messages").retrieve().body(String.class);
    assertThat(messages).contains(transactionId, "PENDING");
  }
}
