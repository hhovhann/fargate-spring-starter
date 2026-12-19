package am.hhovhann.core;

import java.util.Objects;
import java.util.regex.Pattern;

/** One booking event, reduced to what this project needs. It holds no guest or card data. */
public record Booking(Source source, String event, String hotel, String reservation) {

  // Plain identifiers only: a line break or escape code could write fake lines to the console.
  private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._:/-]{0,63}");

  public Booking {
    Objects.requireNonNull(source, "source");
    requireAllowed("event", event);
    requireAllowed("hotel", hotel);
    requireAllowed("reservation", reservation);
  }

  private static void requireAllowed(String field, String value) {
    if (value == null || !ALLOWED.matcher(value).matches()) {
      throw new InvalidBookingException(field);
    }
  }
}
