package am.hhovhann.adapters.ohip;

import am.hhovhann.application.BookingIntake;
import am.hhovhann.core.Booking;
import am.hhovhann.core.InvalidBookingException;
import am.hhovhann.core.Source;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Listens to Opera Cloud for as long as the app runs. Opera Cloud never calls us: we connect to it,
 * and connect again after every interruption, continuing after the last event we handled.
 */
@Component
class OhipListener implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(OhipListener.class);

  private final OhipProperties properties;
  private final OhipProtocol protocol;
  private final BookingIntake intake;
  private final HttpClient http = HttpClient.newHttpClient();

  private volatile Thread worker;
  private volatile String lastOffset;

  OhipListener(OhipProperties properties, OhipProtocol protocol, BookingIntake intake) {
    this.properties = properties;
    this.protocol = protocol;
    this.intake = intake;
  }

  @Override
  public void start() {
    worker = Thread.ofVirtual().name("ohip-listener").start(this::listenUntilStopped);
  }

  @Override
  public void stop() {
    worker.interrupt();
    worker = null;
  }

  @Override
  public boolean isRunning() {
    return worker != null;
  }

  private void listenUntilStopped() {
    try {
      while (!Thread.currentThread().isInterrupted()) {
        listenOnce();
        Thread.sleep(properties.reconnectPause());
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void listenOnce() throws InterruptedException {
    String chain = properties.chain();
    OhipConnection connection =
        new OhipConnection(
            protocol,
            protocol.subscribe(chain, lastOffset),
            Math.toIntExact(properties.maxMessageSize().toBytes()),
            this::handle);
    WebSocket socket = null;
    try {
      socket = open(connection);
      log.info("opera cloud connected chain={} afterOffset={}", chain, lastOffset);
      connection.awaitClosed();
      log.warn("opera cloud disconnected chain={} afterOffset={}", chain, lastOffset);
    } catch (ExecutionException e) {
      log.warn("opera cloud unreachable chain={} cause={}", chain, causeOf(e));
    } finally {
      if (socket != null) {
        socket.abort();
      }
    }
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
    try {
      intake.receive(
          new Booking(Source.OHIP, event.eventName(), event.hotelId(), event.primaryKey()));
    } catch (InvalidBookingException e) {
      // Skipped, not retried: the same event would be refused again and block the ones behind it.
      log.warn("opera cloud event refused field={}", e.field());
    }
    lastOffset = event.offset();
  }

  private static String causeOf(ExecutionException e) {
    return e.getCause().getClass().getSimpleName();
  }
}
