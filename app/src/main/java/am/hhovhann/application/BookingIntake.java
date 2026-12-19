package am.hhovhann.application;

import am.hhovhann.core.Booking;
import am.hhovhann.core.StreamPosition;
import java.util.Optional;

/** Every booking enters here, whichever Opera version sent it. */
public interface BookingIntake {

  void receive(Booking booking);

  /** Saves the booking and our position in the stream together, or neither of them. */
  void receive(Booking booking, StreamPosition position);

  /** Moves on without a booking, when the event at this position cannot be used. */
  void skip(StreamPosition position);

  Optional<String> lastPosition(String chain);
}
