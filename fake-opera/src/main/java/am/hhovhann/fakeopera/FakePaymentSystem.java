package am.hhovhann.fakeopera;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import tools.jackson.databind.json.JsonMapper;

/**
 * Takes bookings like the payment system would. For a new booking it "sends the guest a link", and
 * the guest pays through the app's normal door. A booking that was cancelled first is not paid. The
 * real one applies the hotel's rules in between, adds fees and writes to the guest: none of that is
 * simulated here.
 */
public final class FakePaymentSystem {

  private final JsonMapper json = new JsonMapper();
  private final HttpClient http = HttpClient.newHttpClient();
  private final HttpServer server;
  private final Set<String> events = ConcurrentHashMap.newKeySet();
  private final Set<String> cancelled = ConcurrentHashMap.newKeySet();
  private final List<String> received = new CopyOnWriteArrayList<>();
  private final List<Map<String, String>> links = new CopyOnWriteArrayList<>();
  private final AtomicBoolean refusesOnce = new AtomicBoolean();
  private volatile String key;
  private volatile boolean refuses;
  private volatile boolean hangs;
  private volatile URI app;
  private volatile String appKey;

  /** Port 0 picks a free port. The key is the only one it takes bookings with. */
  public FakePaymentSystem(int port, String key) throws IOException {
    this.key = key;
    server = HttpServer.create(new InetSocketAddress(port), 0);
    server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    server.createContext("/bookings", this::take);
  }

  public FakePaymentSystem start() {
    server.start();
    return this;
  }

  public int port() {
    return server.getAddress().getPort();
  }

  /** Where the guests pay: the app, with the key the payment system has there. */
  public void guestsPayAt(URI address, String key) {
    app = address;
    appKey = key;
  }

  public void knowsOnly(String newKey) {
    key = newKey;
  }

  public void refuses(boolean always) {
    refuses = always;
  }

  /** Takes far longer to answer than anybody waits. */
  public void hangs(boolean always) {
    hangs = always;
  }

  /** Only the next booking is refused. */
  public void refusesOnce() {
    refusesOnce.set(true);
  }

  /**
   * Every booking it took, also one that came again: event, hotel, reservation, event id, and the
   * names of its fields.
   */
  public List<String> received() {
    return List.copyOf(received);
  }

  /** Every guest with a link pays now. Says for each reservation what happened. */
  public List<String> guestsPay() {
    List<String> done = new ArrayList<>();
    for (Map<String, String> booking : links) {
      String what = pay(booking);
      if (!what.endsWith("try again")) {
        links.remove(booking);
      }
      done.add(booking.get("reservation") + " " + what);
    }
    return done;
  }

  private String pay(Map<String, String> booking) {
    if (cancelled.contains(booking.get("hotel") + " " + booking.get("reservation"))) {
      return "cancelled, no payment";
    }
    try {
      HttpRequest request =
          HttpRequest.newBuilder(app.resolve("/api/payments"))
              .header("X-Api-Key", appKey)
              .header("Content-Type", "application/json")
              .POST(HttpRequest.BodyPublishers.ofString(payment(booking)))
              .build();
      int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
      return status >= 500 ? status + ", try again" : "paid " + status;
    } catch (IOException e) {
      return "app away, try again";
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return "stopped, try again";
    }
  }

  // The card is the guest's, and only the payment system knows more of it than these details.
  private static String payment(Map<String, String> booking) {
    String reservation = booking.get("reservation");
    String plain = reservation.replaceAll("[^A-Za-z0-9]", "");
    return """
    {"transactionId":"G-%s-%s","hotel":"%s","reservation":"%s","amount":120.00,"currency":"EUR",\
    "card":{"type":"VISA","lastFour":"4242","approvalCode":"G%s"}}\
    """
        .formatted(
            booking.get("hotel"),
            reservation,
            booking.get("hotel"),
            reservation,
            plain.substring(Math.max(0, plain.length() - 9)));
  }

  private static void sleep() {
    try {
      Thread.sleep(10_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void take(HttpExchange exchange) throws IOException {
    try (exchange) {
      exchange.sendResponseHeaders(answer(exchange), -1);
    }
  }

  private int answer(HttpExchange exchange) throws IOException {
    if (!key.equals(exchange.getRequestHeaders().getFirst("X-Api-Key"))) {
      return 401;
    }
    byte[] body = exchange.getRequestBody().readAllBytes();
    if (hangs) {
      sleep();
    }
    if (hangs || refuses || refusesOnce.getAndSet(false)) {
      return 503;
    }
    @SuppressWarnings("unchecked")
    Map<String, String> booking = new TreeMap<>(json.readValue(body, Map.class));
    received.add(
        String.join(
            " ",
            booking.get("event"),
            booking.get("hotel"),
            booking.get("reservation"),
            booking.get("eventId"),
            String.join(",", booking.keySet())));
    remember(booking);
    return 202;
  }

  /** The same event again changes nothing. */
  private void remember(Map<String, String> booking) {
    if (!events.add(booking.get("eventId"))) {
      return;
    }
    if (booking.get("event").startsWith("NEW")) {
      links.add(booking);
      System.out.println("fake payment system: link sent for " + booking.get("reservation"));
    } else if (booking.get("event").startsWith("CANCEL")) {
      cancelled.add(booking.get("hotel") + " " + booking.get("reservation"));
    }
  }
}
