package am.hhovhann.core;

import java.time.Duration;
import java.util.Optional;

public interface BookingStore {

  /**
   * @return false when we already had this event
   */
  boolean saveIfNew(Booking booking);

  void savePosition(StreamPosition position);

  Optional<String> positionOf(String chain);

  /**
   * Takes one booking that is due, so that no other copy of the app sends it as well. A booking
   * waits while an earlier one of its reservation is not out: still waiting, or given up.
   */
  Optional<DueBooking> claimDue(Duration claimFor);

  void sent(EventId id);

  void retryAfter(EventId id, Duration pause);

  void giveUp(EventId id);
}
