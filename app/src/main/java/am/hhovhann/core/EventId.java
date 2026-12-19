package am.hhovhann.core;

import java.util.Objects;

/** The sender's own id of an event. The same id again means the same event again. */
public record EventId(Source source, String value) {

  public EventId {
    Objects.requireNonNull(source, "source");
    Identifiers.requireAllowed("eventId", value);
  }
}
