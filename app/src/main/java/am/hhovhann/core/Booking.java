package am.hhovhann.core;

import java.util.Objects;

/** One booking event, reduced to what this project needs. It holds no guest or card data. */
public record Booking(EventId id, String event, String hotel, String reservation) {

  public Booking {
    Objects.requireNonNull(id, "id");
    Identifiers.requireAllowed("event", event);
    Identifiers.requireAllowed("hotel", hotel);
    Identifiers.requireAllowed("reservation", reservation);
  }
}
