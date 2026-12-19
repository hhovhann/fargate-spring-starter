package am.hhovhann.adapters.ohip;

/**
 * One event from the stream.
 *
 * @param offset our position in the stream. Oracle defines it as text, not as a number
 */
record OhipEvent(String offset, String eventName, String hotelId, String primaryKey) {}
