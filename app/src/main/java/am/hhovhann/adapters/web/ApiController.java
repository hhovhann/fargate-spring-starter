package am.hhovhann.adapters.web;

import java.net.InetAddress;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Three endpoints, each proving one thing in the demo.
 *
 * <ul>
 *   <li>/hello: which task answered (the ALB spreads requests over tasks)
 *   <li>/notes: the app writes to and reads from the database
 *   <li>/work: burns CPU so autoscaling adds tasks under load
 * </ul>
 */
@RestController
@RequestMapping("/api")
class ApiController {

  record Note(long id, String text, Instant createdAt) {}

  record NewNote(String text) {}

  private final JdbcClient jdbc;

  ApiController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/hello")
  Map<String, String> hello() throws Exception {
    return Map.of(
        "message", "hello from Fargate",
        "task", InetAddress.getLocalHost().getHostName(),
        "version", System.getenv().getOrDefault("APP_VERSION", "local"));
  }

  @PostMapping("/notes")
  ResponseEntity<Map<String, Object>> add(@RequestBody NewNote body) {
    if (body == null || body.text() == null || body.text().isBlank()) {
      return ResponseEntity.badRequest().body(Map.of("error", "text is required"));
    }
    jdbc.sql("insert into note(text) values (:text)").param("text", body.text()).update();
    return ResponseEntity.status(201).body(Map.of("saved", body.text()));
  }

  @GetMapping("/notes")
  List<Note> list() {
    return jdbc.sql("select id, text, created_at from note order by id desc limit 20")
        .query((rs, n) -> new Note(rs.getLong(1), rs.getString(2), rs.getTimestamp(3).toInstant()))
        .list();
  }

  @GetMapping("/work")
  Map<String, Object> work(@RequestParam(defaultValue = "200") int ms) {
    long end = System.nanoTime() + Math.min(ms, 2000) * 1_000_000L;
    double x = 0;
    while (System.nanoTime() < end) {
      x += Math.sqrt(x + 1);
    }
    return Map.of("burnedMs", ms, "result", x > 0);
  }
}
