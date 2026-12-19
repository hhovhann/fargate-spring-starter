package am.hhovhann.adapters.database;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Counts payments where they are saved, so a restart or a second copy changes nothing. */
@Component
class PaymentNumbers implements MeterBinder {

  private static final List<String> STATES = List.of("PENDING", "POSTED", "FAILED");

  private final JdbcClient jdbc;

  PaymentNumbers(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void bindTo(MeterRegistry numbers) {
    for (String state : STATES) {
      Gauge.builder("payments", () -> count(state)).tag("state", state).register(numbers);
    }
  }

  private Long count(String state) {
    return jdbc.sql("select count(*) from payment where state = ?")
        .param(state)
        .query(Long.class)
        .single();
  }
}
