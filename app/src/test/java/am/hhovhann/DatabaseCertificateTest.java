package am.hhovhann;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;

/** Uses the address from application.yml: can somebody pretend to be our database? */
class DatabaseCertificateTest {

  private static final Path AWS = Path.of("database-ca.pem");

  @TempDir private Path folder;

  @Test
  void connectsToADatabaseItKnows() throws Exception {
    try (Connection connection = connect("VERIFY_CA", certificateOfTheDatabase())) {
      assertThat(connection.isValid(2)).isTrue();
    }
  }

  @Test
  void refusesADatabaseItDoesNotKnow() {
    assertThatThrownBy(() -> connect("VERIFY_CA", AWS)).isInstanceOf(SQLException.class);
  }

  @Test
  void refusesAKnownDatabaseWithAnotherName() {
    assertThatThrownBy(() -> connect("VERIFY_IDENTITY", certificateOfTheDatabase()))
        .isInstanceOf(SQLException.class);
  }

  @Test
  void hasNoAddressWhenNobodySaidHowStrictToBe() {
    assertThatThrownBy(() -> address(Map.of("DB_HOST", "localhost")))
        .hasMessageContaining("DB_TLS");
  }

  private Connection connect(String strict, Path known) throws Exception {
    var mysql = IntegrationTest.mysql;
    String address =
        address(Map.of("DB_HOST", mysql.getHost(), "DB_TLS", strict, "DB_CA", store(known)))
            .replace(
                ":3306/starter", ":" + mysql.getFirstMappedPort() + "/" + mysql.getDatabaseName());
    return DriverManager.getConnection(address, mysql.getUsername(), mysql.getPassword());
  }

  private static String address(Map<String, Object> settings) throws IOException {
    StandardEnvironment environment = new StandardEnvironment();
    environment.getPropertySources().addFirst(new MapPropertySource("test", settings));
    new YamlPropertySourceLoader()
        .load("app", new ClassPathResource("application.yml"))
        .forEach(environment.getPropertySources()::addLast);
    return environment.getRequiredProperty("spring.datasource.url");
  }

  private Path certificateOfTheDatabase() {
    Path copy = folder.resolve("database.pem");
    IntegrationTest.mysql.copyFileFromContainer("/var/lib/mysql/ca.pem", copy.toString());
    return copy;
  }

  // The same form the Docker image holds.
  private String store(Path certificates) throws Exception {
    KeyStore store = KeyStore.getInstance("PKCS12");
    store.load(null, null);
    try (InputStream in = Files.newInputStream(certificates)) {
      for (Certificate one : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
        store.setCertificateEntry("ca" + store.size(), one);
      }
    }
    Path file = folder.resolve("ca.p12");
    try (OutputStream out = Files.newOutputStream(file)) {
      store.store(out, "changeit".toCharArray());
    }
    return file.toString();
  }
}
