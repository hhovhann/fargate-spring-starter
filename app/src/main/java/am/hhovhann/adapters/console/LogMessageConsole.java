package am.hhovhann.adapters.console;

import am.hhovhann.core.Booking;
import am.hhovhann.core.MessageConsole;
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
            .formatted(booking.source(), booking.event(), booking.hotel(), booking.reservation()));
  }
}
