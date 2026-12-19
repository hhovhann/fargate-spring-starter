package am.hhovhann.fakeopera;

import java.util.List;

/** Runs the fake Opera Cloud on its own and sends a booking event every few seconds. */
public final class FakeOperaCloudDemo {

  private static final int PORT = 8090;
  private static final long PAUSE_MS = 5000;
  private static final List<String> EVENTS =
      List.of("NEW_RESERVATION", "UPDATE_RESERVATION", "CANCEL_RESERVATION");

  private FakeOperaCloudDemo() {}

  public static void main(String[] args) throws InterruptedException {
    FakeOperaCloud opera = new FakeOperaCloud(PORT).startAndWait();
    System.out.println("fake opera cloud listens on port " + PORT);
    for (int i = 0; ; i++) {
      Thread.sleep(PAUSE_MS);
      String reservation = "R-" + (1001 + i / EVENTS.size());
      opera.publish(new FakeEvent(EVENTS.get(i % EVENTS.size()), "DEMO1", reservation));
    }
  }
}
