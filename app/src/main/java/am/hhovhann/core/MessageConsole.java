package am.hhovhann.core;

/** Shows what came in and what went out. */
public interface MessageConsole {

  void bookingReceived(Booking booking);

  void paymentReceived(Payment payment);

  void paymentSent(Payment payment, OperaVersion opera, PostingResult result);
}
