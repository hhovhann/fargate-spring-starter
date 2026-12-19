package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class OhipPropertiesTest {

  private final ApplicationContextRunner app =
      new ApplicationContextRunner()
          .withUserConfiguration(Settings.class)
          .withPropertyValues(
              "app.ohip.chain=DEMO",
              "app.ohip.connect-timeout=1s",
              "app.ohip.reconnect-pause=1s",
              "app.ohip.max-message-size=1KB",
              "app.ohip.lock-duration=1s");

  @Test
  void refusesAnUnencryptedAddress() {
    app.withPropertyValues("app.ohip.url=ws://opera.example")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("app.ohip.url must start with wss://"));
  }

  @Test
  void acceptsAnEncryptedAddress() {
    app.withPropertyValues("app.ohip.url=wss://opera.example")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void acceptsAnUnencryptedFakeWhenAllowed() {
    app.withPropertyValues("app.ohip.url=ws://localhost:8090", "app.ohip.allow-unencrypted=true")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void refusesToStartWithoutAnAddress() {
    app.run(context -> assertThat(context).hasFailed());
  }

  @Configuration
  @EnableConfigurationProperties(OhipProperties.class)
  static class Settings {}
}
