package am.hhovhann.adapters.ohip;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

/**
 * @param url where Opera Cloud sends its events from
 * @param allowUnencrypted only for a fake Opera on the same machine
 * @param chain the hotel chain we listen to
 * @param connectTimeout how long one attempt to connect may take
 * @param reconnectPause how long to wait before connecting again
 * @param maxMessageSize a larger event ends the connection
 * @param lockDuration after this time without a sign of life, another copy of the app takes over
 */
@Validated
@ConfigurationProperties("app.ohip")
record OhipProperties(
    @NotNull URI url,
    boolean allowUnencrypted,
    @NotBlank String chain,
    @NotNull Duration connectTimeout,
    @NotNull Duration reconnectPause,
    @NotNull DataSize maxMessageSize,
    @NotNull Duration lockDuration) {

  @AssertTrue(message = "app.ohip.url must start with wss://")
  boolean isEncryptedOrAllowed() {
    return url == null || "wss".equals(url.getScheme()) || allowUnencrypted;
  }
}
