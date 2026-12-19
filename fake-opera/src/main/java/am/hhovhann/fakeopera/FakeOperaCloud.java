package am.hhovhann.fakeopera;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.java_websocket.WebSocket;
import org.java_websocket.drafts.Draft_6455;
import org.java_websocket.exceptions.WebsocketNotConnectedException;
import org.java_websocket.framing.CloseFrame;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.protocols.Protocol;
import org.java_websocket.server.WebSocketServer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * A stand-in for Opera Cloud's event stream, for tests and the demo. It follows the field names of
 * Oracle's public schema and refuses a second listener with code 4409, as Oracle documents. It
 * checks no login and was never compared with a real Opera.
 */
public final class FakeOperaCloud extends WebSocketServer {

  // Always sent along, although the app does not ask for it. Tests prove that it is not printed.
  public static final String GUEST_NAME = "Sample Guest";
  public static final String CARD_NUMBER = "4111111111111111";

  private static final int STOP_TIMEOUT_MS = 1000;
  private static final int SECOND_LISTENER = 4409;

  private final JsonMapper json = new JsonMapper();
  private final List<FakeEvent> events = new ArrayList<>();
  private final CountDownLatch started = new CountDownLatch(1);
  private final String run = UUID.randomUUID().toString();
  private int refusedListeners;
  private WebSocket subscriber;
  private String subscriptionId;

  /** Port 0 picks a free port. */
  public FakeOperaCloud(int port) {
    super(
        new InetSocketAddress(port),
        List.of(new Draft_6455(List.of(), List.of(new Protocol("graphql-transport-ws")))));
    setReuseAddr(true);
    setDaemon(true);
  }

  public FakeOperaCloud startAndWait() throws InterruptedException {
    start();
    if (!started.await(10, TimeUnit.SECONDS)) {
      throw new IllegalStateException("The fake Opera Cloud did not start");
    }
    return this;
  }

  public void stopNow() throws InterruptedException {
    stop(STOP_TIMEOUT_MS);
  }

  public synchronized boolean hasSubscriber() {
    return subscriber != null;
  }

  /** Remembers the event and sends it when somebody listens. */
  public synchronized void publish(FakeEvent event) {
    events.add(event);
    if (subscriber != null) {
      send(events.size());
    }
  }

  /** Opera may deliver an event more than once. */
  public synchronized void repeatLast() {
    send(events.size());
  }

  /** How often a second listener tried to connect. */
  public synchronized int refusedListeners() {
    return refusedListeners;
  }

  public synchronized void dropConnection() {
    if (subscriber != null) {
      WebSocket dropped = subscriber;
      subscriber = null;
      dropped.closeConnection(CloseFrame.GOING_AWAY, "dropped on purpose");
    }
  }

  @Override
  public void onStart() {
    started.countDown();
  }

  @Override
  public void onOpen(WebSocket connection, ClientHandshake handshake) {
    // The client speaks first.
  }

  @Override
  public void onMessage(WebSocket connection, String text) {
    JsonNode message = json.readTree(text);
    switch (message.path("type").asString("")) {
      case "connection_init" ->
          connection.send(json.writeValueAsString(Map.of("type", "connection_ack")));
      case "subscribe" -> subscribe(connection, message);
      default -> {}
    }
  }

  private synchronized void subscribe(WebSocket connection, JsonNode message) {
    if (subscriber != null && subscriber != connection) {
      refusedListeners++;
      connection.close(SECOND_LISTENER, "another listener is active");
      return;
    }
    subscriber = connection;
    subscriptionId = message.path("id").asString("");
    String last = message.at("/payload/variables/input/offset").asString("");
    int position = last.isEmpty() ? events.size() : Integer.parseInt(last);
    for (int next = position + 1; next <= events.size(); next++) {
      send(next);
    }
  }

  private void send(int offset) {
    if (!subscriber.isOpen()) {
      return; // Just closed. The listener asks for this event when it comes back.
    }
    FakeEvent event = events.get(offset - 1);
    Map<String, Object> newEvent =
        Map.of(
            "metadata",
                Map.of("offset", String.valueOf(offset), "uniqueEventId", run + ":" + offset),
            "eventName", event.eventName(),
            "hotelId", event.hotelId(),
            "primaryKey", event.reservation(),
            "detail",
                List.of(
                    Map.of("elementName", "GUEST NAME", "newValue", GUEST_NAME),
                    Map.of("elementName", "CARD NUMBER", "newValue", CARD_NUMBER)));
    try {
      subscriber.send(
          json.writeValueAsString(
              Map.of(
                  "id",
                  subscriptionId,
                  "type",
                  "next",
                  "payload",
                  Map.of("data", Map.of("newEvent", newEvent)))));
    } catch (WebsocketNotConnectedException e) {
      // Closed between the check and the sending: the same as above.
    }
  }

  @Override
  public synchronized void onClose(
      WebSocket connection, int code, String reason, boolean byClient) {
    if (connection == subscriber) {
      subscriber = null;
    }
  }

  @Override
  public void onError(WebSocket connection, Exception error) {
    System.err.println("fake opera cloud error: " + error.getClass().getSimpleName());
  }
}
