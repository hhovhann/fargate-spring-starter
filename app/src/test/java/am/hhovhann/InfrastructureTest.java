package am.hhovhann;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The app and its Terraform are written apart. Would the app start on AWS? */
class InfrastructureTest {

  private static final Pattern WITHOUT_DEFAULT = Pattern.compile("\\$\\{([A-Z_]+)}");

  @Test
  void everySettingTheAppNeedsIsThere() throws IOException {
    List<String> needed =
        WITHOUT_DEFAULT
            .matcher(Files.readString(Path.of("src/main/resources/application.yml")))
            .results()
            .map(found -> "{ name = \"" + found.group(1) + "\",")
            .toList();

    assertThat(needed).hasSizeGreaterThan(3);
    assertThat(terraform()).contains(needed);
  }

  // The first one holds the hotels and the callers. The app has no default for them either.
  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(
      strings = {
        "SPRING_APPLICATION_JSON",
        "DB_PASSWORD",
        "OWS_USER",
        "OWS_PASSWORD",
        "PAYMENT_SYSTEM_KEY"
      })
  void comesFromTheSecretStore(String setting) throws IOException {
    assertThat(terraform())
        .contains("{ name = \"" + setting + "\", valueFrom = ")
        .doesNotContain("{ name = \"" + setting + "\", value = ");
  }

  @Test
  void theCertificateOfTheDatabaseIsChecked() throws IOException {
    assertThat(terraform()).contains("{ name = \"DB_TLS\", value = \"VERIFY_IDENTITY\" }");
  }

  private static String terraform() throws IOException {
    return Files.readString(Path.of("../infra/main.tf"));
  }
}
