package am.hhovhann.application;

import am.hhovhann.core.BookingStore;
import am.hhovhann.core.DueBooking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.HotelDirectory;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.PostingResult;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Sends saved bookings to the payment system, with the same rules for trying again as payments. */
@Service
class BookingForwardingService implements BookingForwarding {

  private static final Logger log = LoggerFactory.getLogger(BookingForwardingService.class);

  private final BookingStore store;
  private final Delivery delivery;
  private final HotelDirectory hotels;
  private final MessageConsole console;

  BookingForwardingService(
      BookingStore store, Delivery delivery, HotelDirectory hotels, MessageConsole console) {
    this.store = store;
    this.delivery = delivery;
    this.hotels = hotels;
    this.console = console;
  }

  @Override
  public void sendDue() {
    log.debug("sendDue()");
    Optional<DueBooking> due = store.claimDue(delivery.policy().claimFor());
    while (due.isPresent()) {
      send(due.get());
      due = store.claimDue(delivery.policy().claimFor());
    }
  }

  private void send(DueBooking due) {
    EventId id = due.booking().id();
    // The guest would pay, and the payment could never reach a bill.
    if (!hotels.knows(due.booking().hotel())) {
      log.error("booking of an unknown hotel not sent eventId={}", id.value());
      store.giveUp(id);
      return;
    }
    PostingResult result = delivery.bookingSender().send(due.booking());
    console.bookingSent(due, result);
    if (result != PostingResult.FAILED) {
      store.sent(id);
    } else if (due.attempt() >= delivery.policy().maxAttempts()) {
      log.error("booking given up eventId={} attempts={}", id.value(), due.attempt());
      store.giveUp(id);
    } else {
      store.retryAfter(id, delivery.policy().pauseAfter(due.attempt()));
    }
  }
}
