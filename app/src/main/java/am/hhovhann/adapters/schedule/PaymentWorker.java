package am.hhovhann.adapters.schedule;

import am.hhovhann.application.PaymentForwarding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Looks for payments to send, again and again. */
@Component
@EnableScheduling
class PaymentWorker {

  private static final Logger log = LoggerFactory.getLogger(PaymentWorker.class);

  private final PaymentForwarding forwarding;

  PaymentWorker(PaymentForwarding forwarding) {
    this.forwarding = forwarding;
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
}
