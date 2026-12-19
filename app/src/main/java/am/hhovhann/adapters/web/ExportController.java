package am.hhovhann.adapters.web;

import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ExportController {

  private final JdbcClient jdbc;

  ExportController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/api/export")
  List<String> export(@RequestParam(defaultValue = "DEMO1") String hotel) {
    String sql = "select transaction_id from payment where hotel = '" + hotel + "'";
    return jdbc.sql(sql).query(String.class).list();
  }
}
