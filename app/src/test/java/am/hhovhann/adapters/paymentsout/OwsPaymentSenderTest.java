package am.hhovhann.adapters.paymentsout;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import am.hhovhann.fakeopera.FakeOperaPayments;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** The fake Opera 5.6 knows exactly one kiosk. */
@ExtendWith(OutputCaptureExtension.class)
class OwsPaymentSenderTest {

  // Every character that XML or another encoding could break.
  private static final String PASSWORD = "p<a>s&s\"w'\u00e4\u20ac";

  private static final Logger SPRING =
      (Logger) LoggerFactory.getLogger("org.springframework.web.client");

  private final Level before = SPRING.getLevel();
  private FakeOperaPayments opera;

  @BeforeEach
  void startOpera() throws IOException {
    opera = new FakeOperaPayments(0, "kiosk-7", "lobby", PASSWORD).start();
  }

  @AfterEach
  void restoreTheLog() {
    SPRING.setLevel(before);
  }

  @Test
  void operaTakesThePaymentOfAKioskItKnows() {
    assertThat(send("kiosk-7", "lobby", PASSWORD)).isEqualTo(PostingResult.POSTED);

    assertThat(opera.posted()).containsExactly("OWS DEMO2 R-1 80.00 T-1");
  }

  @ParameterizedTest(name = "[{index}] kiosk {0}, user {1}, password {2}")
  @CsvSource({"kiosk-8, lobby, right", "kiosk-7, somebody, right", "kiosk-7, lobby, wrong"})
  void operaRefusesEverybodyElse(String kiosk, String user, String password) {
    String sent = "right".equals(password) ? PASSWORD : password;

    assertThat(send(kiosk, user, sent)).isEqualTo(PostingResult.FAILED);

    assertThat(opera.attempts()).containsExactly("T-1");
    assertThat(opera.posted()).isEmpty();
  }

  @Test
  void theDetailedLogShowsNoLogin(CapturedOutput output) {
    SPRING.setLevel(Level.DEBUG);

    send("kiosk-7", "lobby", "plain-password");

    // The first one proves that the detailed log was really on.
    assertThat(output).contains("Writing [").doesNotContain("plain-password", "UserPassword");
  }

  private PostingResult send(String kiosk, String user, String password) {
    URI address = URI.create("http://localhost:" + opera.port() + "/ows");
    PaymentsOutProperties settings =
        new PaymentsOutProperties(
            address, address, new OwsLogin(kiosk, user, password), true, Duration.ofSeconds(5));
    Payment payment =
        new Payment("T-1", "DEMO2", "R-1", Amount.of(new BigDecimal("80.00"), "EUR"), null);
    return new OwsPaymentSender(settings).send(payment);
  }
}
