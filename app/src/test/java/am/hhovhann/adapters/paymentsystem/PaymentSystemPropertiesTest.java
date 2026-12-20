package am.hhovhann.adapters.paymentsystem;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class PaymentSystemPropertiesTest {

  private final ApplicationContextRunner app =
      new ApplicationContextRunner()
          .withUserConfiguration(Settings.class)
          .withPropertyValues(
              "app.payment-system.url=https://pay.example",
              "app.payment-system.key=secret-of-the-payment-system",
              "app.payment-system.timeout=3s");

  @Test
  void startsWithAnEncryptedAddressAndAKey() {
    app.run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void refusesToStartWithAnAddressThatIsNotEncrypted() {
    app.withPropertyValues("app.payment-system.url=http://pay.example")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("app.payment-system.url must start with https://"));
  }

  @ParameterizedTest(name = "[{index}] key \"{0}\"")
  @ValueSource(strings = {"", " "})
  void refusesToStartWithoutAKey(String key) {
    app.withPropertyValues("app.payment-system.key=" + key)
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("key")
                .hasMessageNotContaining("secret-of-the-payment-system"));
  }

  @Test
  void theSettingsCanBePrintedWithoutTheKey() {
    app.run(context ->
        assertThat(context.getBean(PaymentSystemProperties.class).toString())
            .contains("https://pay.example")
            .doesNotContain("secret-of-the-payment-system"));
  }

  @Configuration
  @EnableConfigurationProperties(PaymentSystemProperties.class)
  static class Settings {}
}
