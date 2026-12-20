package am.hhovhann.adapters.schedule;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.application.BookingIntake;
import am.hhovhann.core.Booking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.Source;
import am.hhovhann.fakeopera.FakeOperaPayments;
import am.hhovhann.fakeopera.FakePaymentSystem;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DirtiesContext
class PaymentWorkerTest extends IntegrationTest {

  private static FakeOperaPayments opera;
  private static FakePaymentSystem paymentSystem;

  @Autowired private BookingIntake intake;

  @DynamicPropertySource
  static void settings(DynamicPropertyRegistry settings) throws IOException {
    opera = new FakeOperaPayments(0, "test-kiosk", "test-user", "test-password").start();
    settings.add("app.payments-out.cloud-url", () -> "http://localhost:" + opera.port());
    settings.add("app.payments.poll-pause", () -> "100ms");
    paymentSystem = new FakePaymentSystem(0, "test-key-to-payment-system").start();
    paymentSystem.hangs(true);
    settings.add("app.payment-system.url", () -> "http://localhost:" + paymentSystem.port());
  }

  @Test
  void sendsAPaymentWithoutBeingAsked() {
    String transactionId = UUID.randomUUID().toString();

    assertThat(send(http(PAYMENTS), payment(transactionId, "DEMO1", "")).status()).isEqualTo(202);

    await().until(() -> opera.attempts().contains(transactionId));
  }

  // Each of these bookings times out again and again. On one shared thread that would take half a
  // minute, and the payment would wait all that time.
  @Test
  void sendsAPaymentWhileThePaymentSystemHangs() {
    for (int i = 0; i < 5; i++) {
      intake.receive(
          new Booking(
              new EventId(Source.OHIP, UUID.randomUUID().toString()),
              "NEW_RESERVATION",
              "DEMO1",
              "R-" + i));
    }
    String transactionId = UUID.randomUUID().toString();

    assertThat(send(http(PAYMENTS), payment(transactionId, "DEMO1", "")).status()).isEqualTo(202);

    await().until(() -> opera.attempts().contains(transactionId));
  }
}
