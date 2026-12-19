package am.hhovhann.adapters.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import am.hhovhann.adapters.security.SecurityProperties.Caller;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class AuditLogTest {

  private static final SecurityProperties PROPERTIES =
      new SecurityProperties(
          Map.of("support", new Caller("0".repeat(64), Set.of(Permission.MESSAGES_READ))), true);

  private final Logger logger = (Logger) LoggerFactory.getLogger("audit");

  @AfterEach
  void switchOnAgain() {
    logger.setLevel(null);
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"OFF", "ERROR", "WARN"})
  void theAppDoesNotStartWhenLinesWouldBeMissing(String level) {
    logger.setLevel(Level.toLevel(level));

    assertThatIllegalStateException()
        .isThrownBy(() -> new AuditLog(PROPERTIES, new SimpleMeterRegistry()))
        .withMessageContaining("must not be switched off");
  }

  @Test
  void writesDownTheSettingsAtTheStart(CapturedOutput output) {
    new AuditLog(PROPERTIES, new SimpleMeterRegistry());

    assertThat(output)
        .contains("AUDIT may call caller=support permissions=[MESSAGES_READ]")
        .contains("AUDIT api page open=true");
  }
}
