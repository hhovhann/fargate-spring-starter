package am.hhovhann.adapters.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

/** Everything a caller can be allowed to do. An endpoint that is not here is closed. */
enum Permission {
  BOOKINGS_WRITE(HttpMethod.POST, "/opera/onprem/bookings"),
  PAYMENTS_WRITE(HttpMethod.POST, "/api/payments"),
  MESSAGES_READ(HttpMethod.GET, "/api/messages"),
  METRICS_READ(HttpMethod.GET, "/actuator/prometheus");

  private final String endpoint;
  private final RequestMatcher matcher;

  Permission(HttpMethod method, String path) {
    this.endpoint = method + " " + path;
    this.matcher = PathPatternRequestMatcher.withDefaults().matcher(method, path);
  }

  static Optional<Permission> neededFor(HttpServletRequest request) {
    return Arrays.stream(values()).filter(one -> one.matcher.matches(request)).findFirst();
  }

  String endpoint() {
    return endpoint;
  }

  /** The rules and the audit log use the same one, so they cannot disagree about an address. */
  RequestMatcher matcher() {
    return matcher;
  }
}
