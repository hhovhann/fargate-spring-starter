package am.hhovhann.application;

/** Passes saved bookings on to the payment system. */
public interface BookingForwarding {

  /** Sends every booking that is due. Several copies of the app may do this at the same time. */
  void sendDue();
}
