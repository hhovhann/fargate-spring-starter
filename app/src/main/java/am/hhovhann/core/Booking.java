package am.hhovhann.core;

import java.util.Objects;

/** One booking event, reduced to what this project needs. It holds no guest or card data. */
public record Booking(Source source, String event, String hotel, String reservation) {

  public Booking {
    Objects.requireNonNull(source, "source");
    Identifiers.requireAllowed("event", event);
    Identifiers.requireAllowed("hotel", hotel);
    Identifiers.requireAllowed("reservation", reservation);
  }
}
