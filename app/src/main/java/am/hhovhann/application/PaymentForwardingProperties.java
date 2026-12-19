package am.hhovhann.application;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param maxAttempts after this many attempts a payment is given up and stays visible as FAILED
 * @param firstPause the pause after the first failure. It doubles after each further one
 * @param claimFor must be longer than one attempt can take, or two copies could send the same one
 */
@Validated
@ConfigurationProperties("app.payments")
record PaymentForwardingProperties(
    @Min(1) @Max(20) int maxAttempts, @NotNull Duration firstPause, @NotNull Duration claimFor) {

  Duration pauseAfter(int attempt) {
    return firstPause.multipliedBy(1L << (attempt - 1));
  }
}
