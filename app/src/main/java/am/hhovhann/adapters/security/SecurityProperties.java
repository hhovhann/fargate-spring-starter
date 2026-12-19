package am.hhovhann.adapters.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * @param callers name to key and permissions. There is no default: the app never runs unprotected
 * @param apiPage shows the description of the API to everybody, so only for a demo
 */
@Validated
@ConfigurationProperties("app")
record SecurityProperties(@NotEmpty Map<String, @Valid Caller> callers, boolean apiPage) {

  /**
   * @param fingerprint SHA-256 of the key. The key itself is never in our settings
   */
  record Caller(
      @NotNull @Pattern(regexp = "[0-9a-f]{64}", message = "must be a SHA-256 in lower case")
          String fingerprint,
      @NotEmpty Set<Permission> permissions) {}

  @AssertTrue(message = "two app.callers have the same key")
  boolean isEveryKeyDifferent() {
    return callers == null
        || callers.values().stream().map(Caller::fingerprint).distinct().count() == callers.size();
  }
}
