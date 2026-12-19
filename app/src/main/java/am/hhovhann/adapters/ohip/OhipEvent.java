package am.hhovhann.adapters.ohip;

/**
 * One event from the stream.
 *
 * @param offset our position in the stream. Oracle defines it as text, not as a number
 * @param id the same for every delivery of the same event
 */
record OhipEvent(String offset, String id, String eventName, String hotelId, String primaryKey) {}
