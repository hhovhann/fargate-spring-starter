package am.hhovhann.core;

/** Shows what came in and what went out. */
public interface MessageConsole {

  void bookingReceived(Booking booking);

  void paymentReceived(Payment payment);

  void paymentSent(DuePayment due, OperaVersion opera, PostingResult result);

  void bookingSent(DueBooking due, PostingResult result);
}
