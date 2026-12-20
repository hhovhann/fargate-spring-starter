package am.hhovhann.adapters.paymentsystem;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import am.hhovhann.application.BookingForwarding;
import am.hhovhann.application.BookingIntake;
import am.hhovhann.application.PaymentForwarding;
import am.hhovhann.core.Booking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.Source;
import am.hhovhann.fakeopera.FakeOperaPayments;
import am.hhovhann.fakeopera.FakePaymentSystem;
import java.io.IOException;
import java.net.URI;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** A booking comes in, the guest pays in the payment system, and the payment is on the bill. */
@DirtiesContext
class TheWholeCircleTest extends IntegrationTest {

  private static FakePaymentSystem paymentSystem;
  private static FakeOperaPayments opera;

  @Autowired private BookingIntake intake;
  @Autowired private BookingForwarding bookings;
  @Autowired private PaymentForwarding payments;

  // Digits only, so the approval code the fake makes from it stays valid.
  private final String reservation = "R-" + ThreadLocalRandom.current().nextInt(10_000_000);

  @DynamicPropertySource
  static void useTheFakes(DynamicPropertyRegistry settings) throws IOException {
    paymentSystem = new FakePaymentSystem(0, "test-key-to-payment-system").start();
    opera = new FakeOperaPayments(0, "test-kiosk", "test-user", "test-password").start();
    settings.add("app.payment-system.url", () -> "http://localhost:" + paymentSystem.port());
    settings.add("app.payments-out.cloud-url", () -> "http://localhost:" + opera.port());
  }

  // All tests share one database. What other tests left waiting is not for us.
  @BeforeEach
  void startWithNothingWaiting() {
    jdbc.sql("update booking set state = 'SENT' where state = 'PENDING'").update();
    jdbc.sql("delete from payment where state = 'PENDING'").update();
    paymentSystem.guestsPayAt(URI.create(address("")), PAYMENTS);
  }

  @Test
  void theGuestPaysAndThePaymentIsOnTheBill() {
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));
    bookings.sendDue();

    assertThat(paymentSystem.guestsPay()).contains(reservation + " paid 202");
    payments.sendDue();

    assertThat(opera.posted())
        .anyMatch(line -> line.startsWith("OHIP DEMO1 " + reservation + " 120.00 EUR Va 4242"));
  }

  @Test
  void aCancelledBookingIsNotPaid() {
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));
    intake.receive(booking(Source.OHIP, "CANCEL_RESERVATION"));
    bookings.sendDue();

    assertThat(paymentSystem.guestsPay()).contains(reservation + " cancelled, no payment");
    payments.sendDue();

    assertThat(opera.posted()).noneMatch(line -> line.contains(" " + reservation + " "));
  }

  private Booking booking(Source source, String event) {
    return new Booking(
        new EventId(source, UUID.randomUUID().toString()), event, "DEMO1", reservation);
  }
}
