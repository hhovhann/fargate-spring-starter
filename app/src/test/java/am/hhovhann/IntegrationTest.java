package am.hhovhann;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;
import org.testcontainers.mysql.MySQLContainer;

/** Starts the whole app on a real MySQL in Docker. All test classes share one database. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTest {

  @ServiceConnection static final MySQLContainer mysql = new MySQLContainer("mysql:8.4");

  static {
    mysql.start();
  }

  @Autowired protected JdbcClient jdbc;

  @Value("${local.server.port}")
  private int port;

  protected RestClient http() {
    return RestClient.create("http://localhost:" + port);
  }

  /** Looks into every text column of every table of the app. */
  protected boolean isStoredAnywhere(String text) {
    record Column(String table, String name) {}
    List<Column> columns =
        jdbc.sql(
                """
                select table_name, column_name from information_schema.columns
                where table_schema = database() and data_type in ('varchar', 'char', 'mediumtext')\
                """)
            .query((row, n) -> new Column(row.getString(1), row.getString(2)))
            .list();
    return columns.stream()
        .anyMatch(column ->
            jdbc.sql(
                        "select count(*) from `%s` where `%s` like :text"
                            .formatted(column.table(), column.name()))
                    .param("text", "%" + text + "%")
                    .query(Integer.class)
                    .single()
                > 0);
  }
}
