package am.hhovhann;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

/**
 * Integration shape, no business logic: a partner system sends a message (JSON or a SOAP/XML
 * envelope), we save it first, acknowledge it, and pass it on to the next system.
 *
 * <pre>
 *   partner --JSON or XML--> /api/inbound/* --save--> inbound_message --forward--> OUTBOUND_URL
 * </pre>
 *
 * OUTBOUND_URL points to a WireMock stub locally; when empty, forwarding is only logged.
 */
@RestController
@RequestMapping("/api/inbound")
class InboundController {

  private static final Logger log = LoggerFactory.getLogger(InboundController.class);

  private final JdbcClient jdbc;
  private final RestClient outbound;
  private final String outboundUrl;

  InboundController(
      JdbcClient jdbc,
      RestClient.Builder builder,
      @Value("${app.outbound-url:}") String outboundUrl) {
    this.jdbc = jdbc;
    this.outboundUrl = outboundUrl;
    this.outbound = builder.build();
  }

  @PostMapping(path = "/json", consumes = MediaType.APPLICATION_JSON_VALUE)
  ResponseEntity<Map<String, Object>> json(@RequestBody String body) {
    long id = save("JSON", body);
    forward(id, MediaType.APPLICATION_JSON, body);
    return ResponseEntity.accepted().body(Map.of("id", id, "status", "received"));
  }

  @PostMapping(
      path = "/xml",
      consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE},
      produces = MediaType.TEXT_XML_VALUE)
  ResponseEntity<String> xml(@RequestBody String body) {
    long id = save("XML", body);
    forward(id, MediaType.TEXT_XML, body);
    String ack =
        """
        <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
          <soap:Body><Ack><Id>%d</Id><Status>received</Status></Ack></soap:Body>
        </soap:Envelope>
        """
            .formatted(id);
    return ResponseEntity.ok(ack);
  }

  /** Save before anything else, so a crash after this point cannot lose the message. */
  private long save(String format, String body) {
    var keys = new GeneratedKeyHolder();
    jdbc.sql("insert into inbound_message(format, body) values (:f, :b)")
        .param("f", format)
        .param("b", body)
        .update(keys);
    long id = keys.getKey().longValue();
    log.info("inbound id={} format={} bytes={}", id, format, body.length()); // never log the body
    return id;
  }

  private void forward(long id, MediaType type, String body) {
    if (outboundUrl.isBlank()) {
      log.info("inbound id={} forward skipped (no OUTBOUND_URL)", id);
      return;
    }
    try {
      outbound.post().uri(outboundUrl).contentType(type).body(body).retrieve().toBodilessEntity();
      jdbc.sql("update inbound_message set forwarded = true where id = :id")
          .param("id", id)
          .update();
      log.info("inbound id={} forwarded", id);
    } catch (Exception e) {
      // Saved, not forwarded: a retry job would pick these up (next step, see docs/next-steps.md).
      log.warn("inbound id={} forward failed: {}", id, e.toString());
    }
  }
}
