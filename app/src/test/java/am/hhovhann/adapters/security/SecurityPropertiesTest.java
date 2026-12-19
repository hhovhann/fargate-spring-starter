package am.hhovhann.adapters.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class SecurityPropertiesTest {

  private static final String GOOD =
      "835c540b7aa7dd3251d79474d94c7b35b4a20b7ef212b284a86b2d2ed80aad77";

  private final ApplicationContextRunner app =
      new ApplicationContextRunner().withUserConfiguration(Settings.class);

  @Test
  void startsWithAFingerprintAndAPermissionAndNoApiPage() {
    withCaller(GOOD, "messages:read")
        .run(context -> {
          assertThat(context).hasNotFailed();
          SecurityProperties properties = context.getBean(SecurityProperties.class);
          assertThat(properties.callers().get("one").permissions())
              .containsExactly(Permission.MESSAGES_READ);
          assertThat(properties.apiPage()).isFalse();
        });
  }

  @Test
  void refusesToStartWithoutCallers() {
    app.run(context -> assertThat(context).hasFailed());
  }

  @ParameterizedTest(name = "[{index}] fingerprint {0}, permissions {1}")
  @CsvSource(
      delimiter = '|',
      value = {
        "835c540b7aa7dd32 | messages:read",
        "835C540B7AA7DD3251D79474D94C7B35B4A20B7EF212B284A86B2D2ED80AAD77 | messages:read",
        "a key instead of its fingerprint | messages:read",
        "'' | messages:read",
        GOOD + " | ''",
        GOOD + " | everything"
      })
  void refusesToStartWithABadCaller(String fingerprint, String permissions) {
    withCaller(fingerprint, permissions).run(context -> assertThat(context).hasFailed());
  }

  @ParameterizedTest(name = "[{index}] only {0}")
  @CsvSource({"fingerprint, " + GOOD, "permissions, messages:read"})
  void refusesToStartWithHalfACaller(String setting, String value) {
    app.withPropertyValues("app.callers.one." + setting + "=" + value)
        .run(context -> assertThat(context).hasFailed());
  }

  @Test
  void refusesToStartWhenTwoCallersHaveTheSameKey() {
    withCaller(GOOD, "messages:read")
        .withPropertyValues(
            "app.callers.two.fingerprint=" + GOOD, "app.callers.two.permissions=payments:write")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("two app.callers have the same key"));
  }

  private ApplicationContextRunner withCaller(String fingerprint, String permissions) {
    return app.withPropertyValues(
        "app.callers.one.fingerprint=" + fingerprint, "app.callers.one.permissions=" + permissions);
  }

  @Configuration
  @EnableConfigurationProperties(SecurityProperties.class)
  static class Settings {}
}
