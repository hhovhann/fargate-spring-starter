package am.hhovhann.adapters.paymentsout;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class PaymentsOutPropertiesTest {

  private final ApplicationContextRunner app =
      new ApplicationContextRunner()
          .withUserConfiguration(Settings.class)
          .withPropertyValues("app.payments-out.timeout=1s");

  @ParameterizedTest(name = "[{index}] {0} and {1}")
  @CsvSource({
    "http://cloud.example, https://onprem.example",
    "https://a.example, http://b.example"
  })
  void refusesToStartWhenOneAddressIsNotEncrypted(String cloud, String onprem) {
    withAddresses(cloud, onprem)
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("addresses must start with https://"));
  }

  @Test
  void startsWithEncryptedAddresses() {
    withAddresses("https://cloud.example", "https://onprem.example")
        .run(context -> assertThat(context).hasNotFailed());
  }

  private ApplicationContextRunner withAddresses(String cloud, String onprem) {
    return app.withPropertyValues(
        "app.payments-out.cloud-url=" + cloud, "app.payments-out.onprem-url=" + onprem);
  }

  @Configuration
  @EnableConfigurationProperties(PaymentsOutProperties.class)
  static class Settings {}
}
