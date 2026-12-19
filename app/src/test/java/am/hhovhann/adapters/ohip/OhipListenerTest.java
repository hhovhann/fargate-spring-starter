package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.core.Booking;
import am.hhovhann.core.Source;
import am.hhovhann.fakeopera.FakeEvent;
import am.hhovhann.fakeopera.FakeOperaCloud;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;
import tools.jackson.databind.json.JsonMapper;

class OhipListenerTest {

  private final List<Booking> received = new CopyOnWriteArrayList<>();
  private FakeOperaCloud opera;
  private OhipListener listener;

  @BeforeEach
  void startBoth() throws InterruptedException {
    opera = new FakeOperaCloud(0).startAndWait();
    OhipProperties properties =
        new OhipProperties(
            URI.create("ws://localhost:" + opera.getPort()),
            true,
            "DEMO",
            Duration.ofSeconds(2),
            Duration.ofMillis(200),
            DataSize.ofKilobytes(10));
    listener = new OhipListener(properties, new OhipProtocol(new JsonMapper()), received::add);
    listener.start();
    await().until(opera::hasSubscriber);
  }

  @AfterEach
  void stopBoth() throws InterruptedException {
    if (listener.isRunning()) {
      listener.stop();
    }
    opera.stopNow();
  }

  @Test
  void receivesEventsInOrder() {
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-1"));
    opera.publish(new FakeEvent("CANCEL_RESERVATION", "DEMO1", "R-1"));

    await().until(() -> received.size() == 2);
    assertThat(received)
        .containsExactly(
            new Booking(Source.OHIP, "NEW_RESERVATION", "DEMO1", "R-1"),
            new Booking(Source.OHIP, "CANCEL_RESERVATION", "DEMO1", "R-1"));
  }

  @Test
  void missesAndRepeatsNothingWhenTheConnectionDrops() {
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-1"));
    await().until(() -> received.size() == 1);

    opera.dropConnection();
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-2"));
    await().until(opera::hasSubscriber);
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-3"));

    await().until(() -> received.stream().anyMatch(b -> b.reservation().equals("R-3")));
    assertThat(received).extracting(Booking::reservation).containsExactly("R-1", "R-2", "R-3");
  }

  @Test
  void skipsARefusedEventAndGoesOn() {
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-1\nIN   OHIP  fake"));
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-2"));

    await().until(() -> !received.isEmpty());
    assertThat(received).extracting(Booking::reservation).containsExactly("R-2");
  }

  @Test
  void endsTheConnectionWhenItStops() {
    listener.stop();

    await().until(() -> !opera.hasSubscriber());
    assertThat(listener.isRunning()).isFalse();
  }
}
