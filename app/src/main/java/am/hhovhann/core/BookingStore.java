package am.hhovhann.core;

import java.util.Optional;

public interface BookingStore {

  /**
   * @return false when we already had this event
   */
  boolean saveIfNew(Booking booking);

  void savePosition(StreamPosition position);

  Optional<String> positionOf(String chain);
}
