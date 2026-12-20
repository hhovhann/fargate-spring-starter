package am.hhovhann.core;

/**
 * A booking that has to be passed on now.
 *
 * @param attempt 1 for the first time
 */
public record DueBooking(Booking booking, int attempt) {}
