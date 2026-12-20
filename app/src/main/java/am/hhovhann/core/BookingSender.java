package am.hhovhann.core;

/** Passes a booking on to the payment system, which asks the guest to pay. */
public interface BookingSender {

  /**
   * Never throws when the payment system is down: that is the result {@link PostingResult#FAILED}.
   */
  PostingResult send(Booking booking);
}
