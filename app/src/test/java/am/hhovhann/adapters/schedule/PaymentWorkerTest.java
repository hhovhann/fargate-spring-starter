package am.hhovhann.adapters.schedule;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.fakeopera.FakeOperaPayments;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DirtiesContext
class PaymentWorkerTest extends IntegrationTest {

  private static FakeOperaPayments opera;

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry settings) throws IOException {
    opera = new FakeOperaPayments(0, "test-kiosk", "test-user", "test-password").start();
    settings.add("app.payments-out.cloud-url", () -> "http://localhost:" + opera.port());
    settings.add("app.payments.poll-pause", () -> "100ms");
  }

  @Test
  void sendsAPaymentWithoutBeingAsked() {
    String transactionId = UUID.randomUUID().toString();

    assertThat(send(http(PAYMENTS), payment(transactionId, "DEMO1", "")).status()).isEqualTo(202);

    await().until(() -> opera.attempts().contains(transactionId));
  }
}
