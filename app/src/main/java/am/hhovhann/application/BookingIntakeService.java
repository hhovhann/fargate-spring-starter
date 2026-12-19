package am.hhovhann.application;

import am.hhovhann.core.Booking;
import am.hhovhann.core.MessageConsole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class BookingIntakeService implements BookingIntake {

  private static final Logger log = LoggerFactory.getLogger(BookingIntakeService.class);

  private final MessageConsole console;

  BookingIntakeService(MessageConsole console) {
    this.console = console;
  }

  @Override
  public void receive(Booking booking) {
    log.debug("receive(source={}, reservation={})", booking.source(), booking.reservation());
    console.bookingReceived(booking);
  }
}
