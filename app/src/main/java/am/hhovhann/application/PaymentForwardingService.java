package am.hhovhann.application;

import am.hhovhann.core.DuePayment;
import am.hhovhann.core.HotelDirectory;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentConflictException;
import am.hhovhann.core.PaymentStore;
import am.hhovhann.core.PostingResult;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class PaymentForwardingService implements PaymentForwarding {

  private static final Logger log = LoggerFactory.getLogger(PaymentForwardingService.class);

  private final HotelDirectory hotels;
  private final PaymentStore store;
  private final Delivery delivery;
  private final MessageConsole console;

  PaymentForwardingService(
      HotelDirectory hotels, PaymentStore store, Delivery delivery, MessageConsole console) {
    this.hotels = hotels;
    this.store = store;
    this.delivery = delivery;
    this.console = console;
  }

  @Override
  public void receive(Payment payment) {
    log.debug("receive(transactionId={}, hotel={})", payment.transactionId(), payment.hotel());
    hotels.operaOf(payment.hotel()); // Refuses a hotel we could never send the payment to.
    switch (store.save(payment)) {
      case NEW -> console.paymentReceived(payment);
      case SAME -> log.info("payment already known transactionId={}", payment.transactionId());
      case DIFFERENT -> throw new PaymentConflictException();
    }
  }

  @Override
  public void sendDue() {
    log.debug("sendDue()");
    Optional<DuePayment> due = store.claimDue(delivery.policy().claimFor());
    while (due.isPresent()) {
      send(due.get());
      due = store.claimDue(delivery.policy().claimFor());
    }
  }

  private void send(DuePayment due) {
    OperaVersion opera = hotels.operaOf(due.payment().hotel());
    PostingResult result = delivery.senderFor(opera).send(due.payment());
    console.paymentSent(due, opera, result);
    String id = due.payment().transactionId();
    if (result != PostingResult.FAILED) {
      store.posted(id);
    } else if (due.attempt() >= delivery.policy().maxAttempts()) {
      log.error("payment given up transactionId={} attempts={}", id, due.attempt());
      store.giveUp(id);
    } else {
      store.retryAfter(id, delivery.policy().pauseAfter(due.attempt()));
    }
  }
}
