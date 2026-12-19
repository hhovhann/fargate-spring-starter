package am.hhovhann.core;

import java.util.List;

public interface MessageHistory {

  /** Bookings and payments together, newest first. */
  List<SavedMessage> latest(int limit);
}
