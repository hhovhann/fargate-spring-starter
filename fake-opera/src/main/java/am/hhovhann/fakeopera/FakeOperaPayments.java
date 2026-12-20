package am.hhovhann.fakeopera;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Takes payments like Opera Cloud (OHIP) and like Opera 5.6 (OWS). It follows the paths and field
 * names of Oracle's public documents, and refuses a reference it already has. Opera 5.6 also
 * refuses a kiosk it does not know. Only Opera Cloud asks for no login here. How a real Opera
 * answers to a known reference or a wrong login is not documented: that part is our assumption.
 */
public final class FakeOperaPayments {

  public enum Mood {
    NORMAL,
    REFUSES,
    SLOW
  }

  private static final long SLOW_MS = 4000;
  private static final String OWS_HEADER = "http://webservices.micros.com/og/4.3/Core/";
  private static final String OWS_ANSWER =
      """
      <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body>\
      <MakePaymentResponse xmlns="http://webservices.micros.com/og/4.3/ResvAdvanced/">%s\
      </MakePaymentResponse></soap:Body></soap:Envelope>\
      """;

  private final JsonMapper json = new JsonMapper();
  private final HttpServer server;
  private final List<String> login;
  private final Set<String> references = ConcurrentHashMap.newKeySet();
  private final List<String> posted = new CopyOnWriteArrayList<>();
  private final List<String> attempts = new CopyOnWriteArrayList<>();
  private final AtomicReference<Mood> next = new AtomicReference<>();
  private volatile Mood mood = Mood.NORMAL;

  /** Port 0 picks a free port. The other three are the only login that Opera 5.6 knows. */
  public FakeOperaPayments(int port, String kiosk, String user, String password)
      throws IOException {
    login = List.of(kiosk, user, password);
    server = HttpServer.create(new InetSocketAddress(port), 0);
    server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    server.createContext("/csh/v1/hotels/", exchange -> answer(exchange, this::ohip));
    server.createContext("/ows/ResvAdvanced.asmx", exchange -> answer(exchange, this::ows));
  }

  public FakeOperaPayments start() {
    server.start();
    return this;
  }

  public int port() {
    return server.getAddress().getPort();
  }

  public void behave(Mood newMood) {
    mood = newMood;
  }

  /** Only for the next call. After it everything is as before, however fast the app tries again. */
  public void behaveOnce(Mood once) {
    next.set(once);
  }

  /**
   * Every payment on a guest's bill: way in, hotel, reservation, amount, card if any, reference.
   */
  public List<String> posted() {
    return List.copyOf(posted);
  }

  /** The reference of every payment somebody tried to post, also the refused ones. */
  public List<String> attempts() {
    return List.copyOf(attempts);
  }

  private void answer(HttpExchange exchange, Handler handler) throws IOException {
    try (exchange) {
      Mood once = next.getAndSet(null);
      Mood now = once == null ? mood : once;
      if (now == Mood.SLOW) {
        Thread.sleep(SLOW_MS);
      }
      Answer answer =
          now == Mood.REFUSES ? new Answer(500, "") : handler.handle(exchange, body(exchange));
      byte[] text = answer.text().getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(answer.status(), text.length == 0 ? -1 : text.length);
      exchange.getResponseBody().write(text);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (Exception e) {
      throw new IOException("The fake Opera cannot read this payment", e);
    }
  }

  private static byte[] body(HttpExchange exchange) throws IOException {
    return exchange.getRequestBody().readAllBytes();
  }

  private Answer ohip(HttpExchange exchange, byte[] body) {
    String[] path = exchange.getRequestURI().getPath().split("/");
    JsonNode criteria = json.readTree(body).path("criteria");
    JsonNode amount = criteria.path("postingAmount");
    String payment =
        "OHIP %s %s %s %s"
            .formatted(
                path[4],
                path[6],
                amount.path("amount").decimalValue().setScale(2),
                amount.path("currencyCode").asString());
    JsonNode card = criteria.path("paymentMethod").path("paymentCard");
    if (card.isObject()) {
      String lastFour = card.path("cardNumberLast4Digits").asString("");
      payment += " " + card.path("cardType").asString();
      payment += lastFour.isEmpty() ? "" : " " + lastFour;
      payment += " " + card.path("approvalCode").asString();
    }
    return new Answer(post(payment, criteria.path("postingReference").asString()) ? 201 : 409, "");
  }

  private Answer ows(HttpExchange exchange, byte[] body) throws Exception {
    if (!exchange.getRequestHeaders().getFirst("SOAPAction").endsWith("#MakePayment\"")) {
      return new Answer(500, "");
    }
    DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultNSInstance();
    Document message = factory.newDocumentBuilder().parse(new ByteArrayInputStream(body));
    String reference = element(message, "Reference").getTextContent();
    if (!isKnown(message)) {
      attempts.add(reference);
      return new Answer(200, OWS_ANSWER.formatted(failure("NOT_AUTHORIZED")));
    }
    String payment =
        "OWS %s %s %s"
            .formatted(
                element(message, "HotelReference").getAttribute("hotelCode"),
                element(message, "UniqueID").getTextContent(),
                element(message, "Posting").getAttribute("Charge"));
    String info = element(message, "Posting").getAttribute("ShortInfo");
    payment += info.isEmpty() ? "" : " " + info;
    String result =
        post(payment, reference)
            ? "<Result resultStatusFlag=\"SUCCESS\"/>"
            : failure("DUPLICATE_REFERENCE");
    return new Answer(200, OWS_ANSWER.formatted(result));
  }

  private static String failure(String reason) {
    return "<Result resultStatusFlag=\"FAIL\"><Text>" + reason + "</Text></Result>";
  }

  private boolean isKnown(Document message) {
    Element sender = inHeader(message, "Origin");
    Element user = inHeader(message, "UserName");
    Element password = inHeader(message, "UserPassword");
    return sender != null
        && user != null
        && password != null
        && "KIOSK".equals(sender.getAttribute("systemType"))
        && login.equals(
            List.of(
                sender.getAttribute("entityID"), user.getTextContent(), password.getTextContent()));
  }

  private static Element inHeader(Document message, String name) {
    return (Element) message.getElementsByTagNameNS(OWS_HEADER, name).item(0);
  }

  private static Element element(Document message, String name) {
    return (Element) message.getElementsByTagNameNS("*", name).item(0);
  }

  private boolean post(String payment, String reference) {
    attempts.add(reference);
    if (!references.add(reference)) {
      return false;
    }
    posted.add(payment + " " + reference);
    return true;
  }

  private record Answer(int status, String text) {}

  private interface Handler {
    Answer handle(HttpExchange exchange, byte[] body) throws Exception;
  }
}
