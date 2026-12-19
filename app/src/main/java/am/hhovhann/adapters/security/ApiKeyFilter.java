package am.hhovhann.adapters.security;

import am.hhovhann.adapters.security.SecurityProperties.Caller;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/** Finds out who is calling, and writes down what came of it. {@link ApiSecurity} decides. */
class ApiKeyFilter extends OncePerRequestFilter {

  static final String HEADER = "X-Api-Key";

  private final Map<String, Caller> callers;
  private final AuditLog audit;

  ApiKeyFilter(SecurityProperties properties, AuditLog audit) {
    this.callers = properties.callers();
    this.audit = audit;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String key = request.getHeader(HEADER);
    Optional<String> caller = key == null ? Optional.empty() : callerWith(key);
    caller.ifPresent(this::letIn);
    chain.doFilter(request, response);
    writeDown(request, response.getStatus(), caller.orElse(key == null ? "none" : "unknown"));
  }

  private Optional<String> callerWith(String key) {
    byte[] fingerprint = sha256(key);
    return callers.entrySet().stream()
        .filter(one -> MessageDigest.isEqual(fingerprint, bytes(one.getValue().fingerprint())))
        .map(Map.Entry::getKey)
        .findFirst();
  }

  private void letIn(String caller) {
    List<SimpleGrantedAuthority> permissions =
        callers.get(caller).permissions().stream()
            .map(one -> new SimpleGrantedAuthority(one.name()))
            .toList();
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(new PreAuthenticatedAuthenticationToken(caller, null, permissions));
    SecurityContextHolder.setContext(context);
  }

  private void writeDown(HttpServletRequest request, int status, String caller) {
    // Any other address is made up by the caller, and could hold a key or a card number.
    String endpoint =
        Permission.neededFor(request).map(Permission::endpoint).orElse("(not in the table)");
    if (status == HttpStatus.UNAUTHORIZED.value()) {
      audit.refused(caller, endpoint, "no valid key");
    } else if (status == HttpStatus.FORBIDDEN.value()) {
      audit.refused(caller, endpoint, "no permission");
    } else if (changesSomething(request) && HttpStatusCode.valueOf(status).is2xxSuccessful()) {
      audit.accepted(caller, endpoint);
    }
  }

  private static boolean changesSomething(HttpServletRequest request) {
    return !HttpMethod.GET.matches(request.getMethod());
  }

  private static byte[] bytes(String fingerprint) {
    return HexFormat.of().parseHex(fingerprint);
  }

  private static byte[] sha256(String key) {
    try {
      return MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every Java has SHA-256", e);
    }
  }
}
