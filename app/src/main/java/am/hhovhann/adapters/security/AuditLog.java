package am.hhovhann.adapters.security;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Who called and who was refused. Never writes a key, or an address made up by the caller. */
@Component
class AuditLog {

  // Its own name, so these lines can be kept apart and longer than the others.
  private static final Logger audit = LoggerFactory.getLogger("audit");

  private final Counter refused;

  AuditLog(SecurityProperties properties, MeterRegistry numbers) {
    this.refused = numbers.counter("calls.refused");
    if (!audit.isInfoEnabled()) {
      throw new IllegalStateException("The audit log must not be switched off");
    }
    properties
        .callers()
        .forEach((name, caller) ->
            audit.info("AUDIT may call caller={} permissions={}", name, caller.permissions()));
    audit.info("AUDIT api page open={}", properties.apiPage());
  }

  void accepted(String caller, String endpoint) {
    audit.info("AUDIT accepted caller={} endpoint={}", caller, endpoint);
  }

  void refused(String caller, String endpoint, String reason) {
    refused.increment();
    audit.warn("AUDIT refused caller={} endpoint={} reason={}", caller, endpoint, reason);
  }
}
