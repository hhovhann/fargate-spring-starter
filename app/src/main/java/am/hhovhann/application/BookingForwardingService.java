package am.hhovhann.application;

import am.hhovhann.core.BookingSender;
import am.hhovhann.core.BookingStore;
import am.hhovhann.core.DueBooking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.PostingResult;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Sends saved bookings with the same rules for trying again as payments. */
@Service
class BookingForwardingService implements BookingForwarding {

  private static final Logger log = LoggerFactory.getLogger(BookingForwardingService.class);

  private final BookingStore store;
  private final BookingSender sender;
  private final PaymentForwardingProperties policy;
  private final MessageConsole console;

  BookingForwardingService(
      BookingStore store,
      BookingSender sender,
      PaymentForwardingProperties policy,
      MessageConsole console) {
    this.store = store;
    this.sender = sender;
    this.policy = policy;
    this.console = console;
  }

  @Override
  public void sendDue() {
    log.debug("sendDue()");
    Optional<DueBooking> due = store.claimDue(policy.claimFor());
    while (due.isPresent()) {
      send(due.get());
      due = store.claimDue(policy.claimFor());
    }
  }

  private void send(DueBooking due) {
    PostingResult result = sender.send(due.booking());
    console.bookingSent(due, result);
    EventId id = due.booking().id();
    if (result != PostingResult.FAILED) {
      store.sent(id);
    } else if (due.attempt() >= policy.maxAttempts()) {
      log.error("booking given up eventId={} attempts={}", id.value(), due.attempt());
      store.giveUp(id);
    } else {
      store.retryAfter(id, policy.pauseAfter(due.attempt()));
    }
  }
}
