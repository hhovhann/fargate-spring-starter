package am.hhovhann.adapters.console;

import am.hhovhann.core.Booking;
import am.hhovhann.core.Card;
import am.hhovhann.core.DueBooking;
import am.hhovhann.core.DuePayment;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import am.hhovhann.core.Source;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class LogMessageConsole implements MessageConsole {

  // Its own name, so the demo can show these lines alone.
  private static final Logger messages = LoggerFactory.getLogger("messages");

  private final Map<Source, Counter> bookings = new EnumMap<>(Source.class);

  LogMessageConsole(MeterRegistry numbers) {
    // All of them from the start: an alarm for "no bookings" needs a zero, and not nothing.
    for (Source source : Source.values()) {
      bookings.put(source, numbers.counter("bookings.received", "source", source.name()));
    }
  }

  @Override
  public void bookingReceived(Booking booking) {
    bookings.get(booking.id().source()).increment();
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

  @Override
  public void bookingSent(DueBooking due, PostingResult result) {
    Booking booking = due.booking();
    messages.info(
        "OUT  PAY   booking event=%-18s hotel=%s reservation=%s result=%s attempt=%d"
            .formatted(
                booking.event(),
                booking.hotel(),
                booking.reservation(),
                result == PostingResult.FAILED ? "FAILED" : "SENT",
                due.attempt()));
  }

  private static String describe(Payment payment) {
    Card card = payment.card();
    return "payment hotel=%s reservation=%s amount=%s%s"
        .formatted(
            payment.hotel(),
            payment.reservation(),
            payment.amount(),
            card == null
                ? ""
                : " card=%s approval=%s".formatted(card.shown(), card.approvalCode()));
  }
}
