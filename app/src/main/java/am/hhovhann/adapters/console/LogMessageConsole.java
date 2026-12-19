package am.hhovhann.adapters.console;

import am.hhovhann.core.Booking;
import am.hhovhann.core.DuePayment;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class LogMessageConsole implements MessageConsole {

  // Its own name, so the demo can show these lines alone.
  private static final Logger messages = LoggerFactory.getLogger("messages");

  @Override
  public void bookingReceived(Booking booking) {
    messages.info(
        "IN   %-5s event=%-18s hotel=%s reservation=%s"
            .formatted(
                booking.id().source(), booking.event(), booking.hotel(), booking.reservation()));
  }

  @Override
  public void paymentReceived(Payment payment) {
    messages.info("IN   PAY   " + describe(payment));
  }

  @Override
  public void paymentSent(DuePayment due, OperaVersion opera, PostingResult result) {
    String through =
        switch (opera) {
          case CLOUD -> "OHIP";
          case ONPREM -> "OWS";
        };
    messages.info(
        "OUT  %-5s %s result=%s attempt=%d"
            .formatted(through, describe(due.payment()), result, due.attempt()));
  }

  private static String describe(Payment payment) {
    return "payment hotel=%s reservation=%s amount=%s"
        .formatted(payment.hotel(), payment.reservation(), payment.amount());
  }
}
