package am.hhovhann.adapters.ohip;

import am.hhovhann.application.BookingIntake;
import am.hhovhann.core.Booking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.InvalidFieldException;
import am.hhovhann.core.ListenerLock;
import am.hhovhann.core.Source;
import am.hhovhann.core.StreamPosition;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Listens to Opera Cloud while this copy of the app holds the lock. Opera Cloud never calls us: we
 * connect to it, always after the last position in the database. So it makes no difference whether
 * the connection dropped, the app was restarted or another copy took over.
 */
@Component
class OhipListener implements SmartLifecycle, MeterBinder {

  private static final Logger log = LoggerFactory.getLogger(OhipListener.class);
  private static final Duration STOP_TIMEOUT = Duration.ofSeconds(5);

  private final OhipProperties properties;
  private final OhipProtocol protocol;
  private final BookingIntake intake;
  private final ListenerLock lock;
  private final HttpClient http = HttpClient.newHttpClient();
  private final String me = UUID.randomUUID().toString();

  private volatile boolean running;
  private volatile boolean connected;
  private Thread worker;

  OhipListener(
      OhipProperties properties, OhipProtocol protocol, BookingIntake intake, ListenerLock lock) {
    this.properties = properties;
    this.protocol = protocol;
    this.intake = intake;
    this.lock = lock;
  }

  @Override
  public void start() {
    running = true;
    worker = Thread.ofVirtual().name("ohip-listener").start(this::listenUntilStopped);
  }

  @Override
  public void stop() {
    running = false;
    worker.interrupt();
    try {
      worker.join(STOP_TIMEOUT);
      lock.release(properties.chain(), me); // Another copy can take over at once.
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (RuntimeException e) {
      log.warn("listener lock not released cause={}", e.getClass().getSimpleName());
    }
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  @Override
  public void bindTo(MeterRegistry numbers) {
    Gauge.builder("opera.cloud.connected", () -> connected ? 1 : 0).register(numbers);
  }

  private void listenUntilStopped() {
    try {
      while (running) {
        listenOnce();
        Thread.sleep(properties.reconnectPause());
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void listenOnce() throws InterruptedException {
    WebSocket socket = null;
    try {
      if (!holdLock()) {
        return;
      }
      String position = intake.lastPosition(properties.chain()).orElse(null);
      OhipConnection connection = connectionAfter(position);
      socket = open(connection);
      connected = true;
      log.info("opera cloud connected chain={} after position={}", properties.chain(), position);
      stayWhileWeHoldTheLock(connection);
      log.warn("opera cloud disconnected chain={}", properties.chain());
    } catch (ExecutionException e) {
      logFailure(e.getCause());
    } catch (RuntimeException e) {
      logFailure(e);
    } finally {
      connected = false;
      if (socket != null) {
        socket.abort();
      }
    }
  }

  private void stayWhileWeHoldTheLock(OhipConnection connection) throws InterruptedException {
    Duration signOfLife = properties.lockDuration().dividedBy(3);
    boolean stay = true;
    while (stay) {
      stay = !connection.awaitClosed(signOfLife) && holdLock();
    }
  }

  private boolean holdLock() {
    return lock.hold(properties.chain(), me, properties.lockDuration());
  }

  private OhipConnection connectionAfter(String position) {
    return new OhipConnection(
        protocol,
        protocol.subscribe(properties.chain(), position),
        Math.toIntExact(properties.maxMessageSize().toBytes()),
        this::handle);
  }

  private WebSocket open(OhipConnection connection)
      throws InterruptedException, ExecutionException {
    return http.newWebSocketBuilder()
        .subprotocols(OhipProtocol.SUBPROTOCOL)
        .connectTimeout(properties.connectTimeout())
        .buildAsync(properties.url(), connection)
        .get();
  }

  private void handle(OhipEvent event) {
    StreamPosition position = new StreamPosition(properties.chain(), event.offset());
    try {
      EventId id = new EventId(Source.OHIP, event.id());
      intake.receive(
          new Booking(id, event.eventName(), event.hotelId(), event.primaryKey()), position);
    } catch (InvalidFieldException e) {
      // Skipped, not retried: the same event would be refused again and block the ones behind it.
      log.warn("opera cloud event refused field={}", e.field());
      intake.skip(position);
    }
  }

  private void logFailure(Throwable cause) {
    log.warn(
        "opera cloud listener failed chain={} cause={}",
        properties.chain(),
        cause.getClass().getSimpleName());
  }
}
