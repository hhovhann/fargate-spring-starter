package am.hhovhann.adapters.paymentsystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.Together;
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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** A booking goes on to the payment system, the guest pays, and the payment is on the bill. */
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class BookingForwardingTest extends IntegrationTest {

  private static final String KEY = "test-key-to-payment-system";

  private static FakePaymentSystem paymentSystem;
  private static FakeOperaPayments opera;

  @Autowired private BookingIntake intake;
  @Autowired private BookingForwarding bookings;
  @Autowired private PaymentForwarding payments;

  // Digits only, so the approval code the fake makes from it stays valid.
  private final String reservation = "R-" + ThreadLocalRandom.current().nextInt(10_000_000);

  @DynamicPropertySource
  static void useTheFakes(DynamicPropertyRegistry settings) throws IOException {
    paymentSystem = new FakePaymentSystem(0, KEY).start();
    opera = new FakeOperaPayments(0, "test-kiosk", "test-user", "test-password").start();
    settings.add("app.payment-system.url", () -> "http://localhost:" + paymentSystem.port());
    settings.add("app.payments-out.cloud-url", () -> "http://localhost:" + opera.port());
  }

  // All tests share one database. Bookings that other tests left waiting are not for us.
  @BeforeEach
  void startWithoutWaitingBookings() {
    jdbc.sql("update booking set state = 'SENT' where state = 'PENDING'").update();
    jdbc.sql("delete from payment where state = 'PENDING'").update();
    paymentSystem.guestsPayAt(URI.create(address("")), PAYMENTS);
  }

  @AfterEach
  void calmDown() {
    paymentSystem.refuses(false);
    paymentSystem.knowsOnly(KEY);
  }

  @ParameterizedTest(name = "[{index}] from {0}")
  @EnumSource(Source.class)
  void aBookingReachesThePaymentSystemOnceWithItsFactsOnly(Source source, CapturedOutput output) {
    Booking booking = booking(source, "NEW_RESERVATION");

    intake.receive(booking);
    intake.receive(booking);
    bookings.sendDue();
    bookings.sendDue();

    assertThat(mine())
        .containsExactly(
            "NEW_RESERVATION DEMO1 %s %s event,eventId,hotel,reservation,source"
                .formatted(reservation, booking.id().value()));
    assertThat(output)
        .containsOnlyOnce(
            "OUT  PAY   booking event=%-18s hotel=DEMO1 reservation=%s result=SENT attempt=1"
                .formatted("NEW_RESERVATION", reservation));
  }

  @Test
  void triesAgainUntilThePaymentSystemTakesIt(CapturedOutput output) {
    paymentSystem.refusesOnce();
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));

    await()
        .until(() -> {
          bookings.sendDue();
          return mine().size() == 1;
        });

    assertThat(output).contains("result=FAILED attempt=1", "result=SENT attempt=2");
  }

  @Test
  void givesUpAfterTheConfiguredAttemptsAndStaysVisible(CapturedOutput output) {
    paymentSystem.refuses(true);
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));

    await()
        .until(() -> {
          bookings.sendDue();
          return stateOfMine().equals("NEW_RESERVATION FAILED");
        });
    paymentSystem.refuses(false);
    bookings.sendDue();

    assertThat(mine()).isEmpty();
    assertThat(output).contains("result=FAILED attempt=3", "booking given up");
    assertThat(http(SUPPORT).get().uri("/api/messages").retrieve().body(String.class))
        .contains(reservation, "NEW_RESERVATION FAILED");
  }

  @Test
  void isRefusedWithoutTheRightKey(CapturedOutput output) {
    paymentSystem.knowsOnly("another-key");
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));

    bookings.sendDue();

    assertThat(mine()).isEmpty();
    assertThat(output).contains("result=FAILED attempt=1").doesNotContain(KEY);
  }

  @Test
  void aCancellationWaitsForItsBooking() {
    paymentSystem.refusesOnce();
    intake.receive(booking(Source.OHIP, "NEW_RESERVATION"));
    intake.receive(booking(Source.OHIP, "CANCEL_RESERVATION"));

    bookings.sendDue();
    // The booking failed once and waits for its next attempt, so its cancellation has to wait too.
    assertThat(mine()).isEmpty();
    await()
        .until(() -> {
          bookings.sendDue();
          return mine().size() == 2;
        });

    assertThat(mine())
        .extracting(line -> line.split(" ")[0])
        .containsExactly("NEW_RESERVATION", "CANCEL_RESERVATION");
  }

  @Test
  void twoCopiesNeverSendTheSameBooking() throws Exception {
    for (int i = 0; i < 20; i++) {
      intake.receive(
          new Booking(
              new EventId(Source.OHIP, UUID.randomUUID().toString()),
              "NEW_RESERVATION",
              "DEMO1",
              reservation + "-" + i));
    }

    Together.run(
        4,
        () -> {
          bookings.sendDue();
          return null;
        });

    assertThat(paymentSystem.received().stream().filter(line -> line.contains(reservation + "-")))
        .hasSize(20)
        .doesNotHaveDuplicates();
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

  private List<String> mine() {
    return paymentSystem.received().stream()
        .filter(line -> line.contains(" " + reservation + " "))
        .toList();
  }

  private String stateOfMine() {
    return jdbc.sql("select concat(event, ' ', state) from booking where reservation = :r")
        .param("r", reservation)
        .query(String.class)
        .single();
  }
}
