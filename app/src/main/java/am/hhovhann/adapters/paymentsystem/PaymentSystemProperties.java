package am.hhovhann.adapters.paymentsystem;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param url where the payment system takes bookings
 * @param key how the payment system knows us
 * @param allowUnencrypted only for a fake payment system on the same machine
 * @param timeout how long we wait, so a slow payment system cannot hold us up
 */
@Validated
@ConfigurationProperties("app.payment-system")
record PaymentSystemProperties(
    @NotNull URI url, @NotBlank String key, boolean allowUnencrypted, @NotNull Duration timeout) {

  @AssertTrue(message = "app.payment-system.url must start with https://")
  boolean isEncryptedOrAllowed() {
    return url == null || allowUnencrypted || "https".equals(url.getScheme());
  }

  /** Somebody may print our settings one day. The key must not be in them. */
  @Override
  public String toString() {
    return "PaymentSystemProperties[url=" + url + "]";
  }
}
