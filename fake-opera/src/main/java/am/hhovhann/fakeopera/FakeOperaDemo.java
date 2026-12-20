package am.hhovhann.fakeopera;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/** Runs both fake Operas on their own, and sends a booking event every few seconds. */
public final class FakeOperaDemo {

  private static final int EVENTS_PORT = 8090;
  private static final int PAYMENTS_PORT = 8091;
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
    int shown = 0;
    System.out.println("fake opera: events on " + EVENTS_PORT + ", payments on " + PAYMENTS_PORT);
    for (int i = 0; ; i++) {
      Thread.sleep(pauseMs);
      // Every event has its own number, so that a missing or doubled one is easy to see.
      String reservation = "R-" + (1001 + i);
      opera.publish(new FakeEvent(EVENTS.get(i % EVENTS.size()), "DEMO1", reservation));
      System.out.println("fake opera: sent " + reservation);
      List<String> bills = payments.posted();
      if (bills.size() > shown) {
        shown = bills.size();
        int different = Set.copyOf(bills).size();
        System.out.println("fake opera: payments on bills " + shown + " different " + different);
      }
    }
  }
}
