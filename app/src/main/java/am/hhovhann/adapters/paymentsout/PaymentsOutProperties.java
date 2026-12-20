package am.hhovhann.adapters.paymentsout;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param cloudUrl Opera Cloud (OHIP)
 * @param onpremUrl Opera 5.6 (OWS)
 * @param onpremLogin Opera 5.6 takes payments only from a kiosk it knows
 * @param allowUnencrypted only for fake Operas on the same machine
 * @param timeout how long we wait for an answer, so a slow Opera cannot block us
 */
@Validated
@ConfigurationProperties("app.payments-out")
record PaymentsOutProperties(
    @NotNull URI cloudUrl,
    @NotNull URI onpremUrl,
    @NotNull @Valid OwsLogin onpremLogin,
    boolean allowUnencrypted,
    @NotNull Duration timeout) {

  @AssertTrue(message = "the app.payments-out addresses must start with https://")
  boolean isEncryptedOrAllowed() {
    return allowUnencrypted || (isEncrypted(cloudUrl) && isEncrypted(onpremUrl));
  }

  private static boolean isEncrypted(URI url) {
    return url == null || "https".equals(url.getScheme());
  }
}
