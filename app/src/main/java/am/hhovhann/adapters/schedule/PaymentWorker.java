package am.hhovhann.adapters.schedule;

import am.hhovhann.application.BookingForwarding;
import am.hhovhann.application.PaymentForwarding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Looks for payments and bookings to send, again and again. */
@Component
@EnableScheduling
class PaymentWorker {

  private static final Logger log = LoggerFactory.getLogger(PaymentWorker.class);

  private final PaymentForwarding forwarding;
  private final BookingForwarding bookings;

  PaymentWorker(PaymentForwarding forwarding, BookingForwarding bookings) {
    this.forwarding = forwarding;
    this.bookings = bookings;
  }

  @Scheduled(
      initialDelayString = "${app.payments.poll-pause}",
      fixedDelayString = "${app.payments.poll-pause}")
  void sendDue() {
    try {
      forwarding.sendDue();
    } catch (RuntimeException e) {
      // Nothing is lost: the payments are saved, and the next run tries again.
      log.warn("payments not sent cause={}", e.getClass().getSimpleName());
    }
  }

  // A run of its own, on its own thread (see Scheduling): a payment system that is down never holds
  // up the payments.
  @Scheduled(
      initialDelayString = "${app.payments.poll-pause}",
      fixedDelayString = "${app.payments.poll-pause}")
  void sendBookings() {
    try {
      bookings.sendDue();
    } catch (RuntimeException e) {
      log.warn("bookings not sent cause={}", e.getClass().getSimpleName());
    }
  }
}
