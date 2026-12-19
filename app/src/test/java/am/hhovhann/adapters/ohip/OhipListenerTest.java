package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.application.BookingIntake;
import am.hhovhann.core.Booking;
import am.hhovhann.core.ListenerLock;
import am.hhovhann.core.StreamPosition;
import am.hhovhann.fakeopera.FakeEvent;
import am.hhovhann.fakeopera.FakeOperaCloud;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;
import tools.jackson.databind.json.JsonMapper;

/** Everything between Opera Cloud and the moment a booking is saved. Saving has its own tests. */
class OhipListenerTest {

  private final MemoryIntake intake = new MemoryIntake();
  private final MemoryLock lock = new MemoryLock();
  private final List<OhipListener> listeners = new ArrayList<>();
  private FakeOperaCloud opera;

  @BeforeEach
  void startOpera() throws InterruptedException {
    opera = new FakeOperaCloud(0).startAndWait();
  }

  @AfterEach
  void stopAll() throws InterruptedException {
    listeners.stream().filter(OhipListener::isRunning).forEach(OhipListener::stop);
    opera.stopNow();
  }

  @Test
  void receivesEventsInOrder() {
    startConnectedListener();
    publish("R-1", "R-2", "R-3");

    awaitReservations("R-1", "R-2", "R-3");
  }

  @Test
  void missesAndRepeatsNothingWhenTheConnectionDrops() {
    startConnectedListener();
    publish("R-1");
    awaitReservations("R-1");

    opera.dropConnection();
    publish("R-2");
    await().until(opera::hasSubscriber);
    publish("R-3");

    awaitReservations("R-1", "R-2", "R-3");
  }

  @Test
  void continuesWhereAnotherListenerStopped() {
    OhipListener first = startConnectedListener();
    publish("R-1");
    awaitReservations("R-1");
    first.stop();
    publish("R-2", "R-3");

    startConnectedListener();

    awaitReservations("R-1", "R-2", "R-3");
  }

  @Test
  void onlyOneListensAndTheOtherTakesOver() {
    OhipListener first = startConnectedListener();
    start();
    await().until(() -> lock.refused >= 2);
    assertThat(opera.refusedListeners()).isZero();

    first.stop();
    await().until(opera::hasSubscriber);
    publish("R-1");

    awaitReservations("R-1");
  }

  @Test
  void leavesWhenItLosesTheLock() {
    startConnectedListener();

    lock.giveTo("another copy");

    await().until(() -> !opera.hasSubscriber());
  }

  @Test
  void triesAgainWhenOperaHasAnotherListener() {
    startConnectedListener();
    lock.giveTo(null); // Both may try now, as if the lock had failed.
    lock.letEverybodyIn = true;
    start();

    await().until(() -> opera.refusedListeners() >= 2);
    assertThat(listeners).allMatch(OhipListener::isRunning);
  }

  @Test
  void skipsARefusedEventAndGoesOn() {
    startConnectedListener();
    publish("R-1\nIN   OHIP  fake", "R-2");

    awaitReservations("R-2");
    assertThat(intake.lastPosition("DEMO")).contains("2");
  }

  @Test
  void goesOnWhenSavingFailedForAMoment() {
    startConnectedListener();
    publish("R-1");
    awaitReservations("R-1");

    intake.failures = 1;
    publish("R-2", "R-3");

    awaitReservations("R-1", "R-2", "R-3");
  }

  private OhipListener startConnectedListener() {
    OhipListener listener = start();
    await().until(opera::hasSubscriber);
    return listener;
  }

  private OhipListener start() {
    OhipProperties properties =
        new OhipProperties(
            URI.create("ws://localhost:" + opera.getPort()),
            true,
            "DEMO",
            Duration.ofSeconds(2),
            Duration.ofMillis(100),
            DataSize.ofKilobytes(10),
            Duration.ofMillis(300));
    OhipListener listener =
        new OhipListener(properties, new OhipProtocol(new JsonMapper()), intake, lock);
    listeners.add(listener);
    listener.start();
    return listener;
  }

  private void publish(String... reservations) {
    for (String reservation : reservations) {
      opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", reservation));
    }
  }

  private void awaitReservations(String... expected) {
    await()
        .untilAsserted(() ->
            assertThat(intake.received).extracting(Booking::reservation).containsExactly(expected));
  }

  private static final class MemoryIntake implements BookingIntake {
    private final List<Booking> received = new CopyOnWriteArrayList<>();
    private final Map<String, String> positions = new ConcurrentHashMap<>();
    private volatile int failures;

    @Override
    public void receive(Booking booking) {
      throw new UnsupportedOperationException("Opera Cloud always sends a position");
    }

    @Override
    public void receive(Booking booking, StreamPosition position) {
      if (failures > 0) {
        failures--;
        throw new IllegalStateException("not saved");
      }
      received.add(booking);
      skip(position);
    }

    @Override
    public void skip(StreamPosition position) {
      positions.put(position.chain(), position.position());
    }

    @Override
    public Optional<String> lastPosition(String chain) {
      return Optional.ofNullable(positions.get(chain));
    }
  }

  private static final class MemoryLock implements ListenerLock {
    private String holder;
    private volatile int refused;
    private volatile boolean letEverybodyIn;

    @Override
    public synchronized boolean hold(String chain, String owner, Duration duration) {
      if (letEverybodyIn) {
        return true;
      }
      if (holder == null) {
        holder = owner;
      }
      if (!holder.equals(owner)) {
        refused++;
      }
      return holder.equals(owner);
    }

    @Override
    public synchronized void release(String chain, String owner) {
      if (owner.equals(holder)) {
        holder = null;
      }
    }

    private synchronized void giveTo(String newHolder) {
      holder = newHolder;
    }
  }
}
