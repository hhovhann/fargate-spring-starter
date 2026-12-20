package am.hhovhann.fakeopera;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;

/**
 * Runs both fake Operas and the fake payment system on their own, and sends a booking event every
 * few seconds. Unless GUEST_PAYS is "false", each guest with a link pays a few seconds later.
 */
public final class FakeOperaDemo {

  private static final int EVENTS_PORT = 8090;
  private static final int PAYMENTS_PORT = 8091;
  private static final int PAYMENT_SYSTEM_PORT = 8092;
  private static final String DEFAULT_PAUSE_MS = "5000";
  private static final List<String> EVENTS =
      List.of("NEW_RESERVATION", "UPDATE_RESERVATION", "CANCEL_RESERVATION");

  private FakeOperaDemo() {}

  public static void main(String[] args) throws InterruptedException, IOException {
    long pauseMs = Long.parseLong(System.getenv().getOrDefault("PAUSE_MS", DEFAULT_PAUSE_MS));
    FakeOperaCloud opera = new FakeOperaCloud(EVENTS_PORT).startAndWait();
    FakeOperaPayments payments =
        new FakeOperaPayments(
                PAYMENTS_PORT,
                System.getenv("OWS_KIOSK"),
                System.getenv("OWS_USER"),
                System.getenv("OWS_PASSWORD"))
            .start();
    Runnable guestsPay = startPaymentSystem();
    int shown = 0;
    System.out.println("fake opera: events on " + EVENTS_PORT + ", payments on " + PAYMENTS_PORT);
    for (int i = 0; ; i++) {
      Thread.sleep(pauseMs);
      // Every event has its own number, so that a missing or doubled one is easy to see.
      String reservation = "R-" + (1001 + i);
      opera.publish(new FakeEvent(EVENTS.get(i % EVENTS.size()), "DEMO1", reservation));
      System.out.println("fake opera: sent " + reservation);
      guestsPay.run();
      List<String> bills = payments.posted();
      if (bills.size() > shown) {
        shown = bills.size();
        int different = Set.copyOf(bills).size();
        System.out.println("fake opera: payments on bills " + shown + " different " + different);
      }
    }
  }

  /** The guests with a link pay through the app, unless GUEST_PAYS is "false". */
  private static Runnable startPaymentSystem() throws IOException {
    FakePaymentSystem paymentSystem =
        new FakePaymentSystem(PAYMENT_SYSTEM_PORT, System.getenv("PAYMENT_SYSTEM_KEY")).start();
    System.out.println("fake payment system: bookings on " + PAYMENT_SYSTEM_PORT);
    if ("false".equals(System.getenv("GUEST_PAYS"))) {
      return () -> {};
    }
    paymentSystem.guestsPayAt(URI.create(System.getenv("APP_URL")), System.getenv("APP_KEY"));
    return () ->
        paymentSystem
            .guestsPay()
            .forEach(paid -> System.out.println("fake payment system: " + paid));
  }
}
