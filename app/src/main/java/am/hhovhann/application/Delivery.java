package am.hhovhann.application;

import am.hhovhann.core.BookingSender;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.PaymentSender;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * How messages leave: which sender serves which Opera and the payment system, and how often we try.
 */
@Component
class Delivery {

  private final Map<OperaVersion, PaymentSender> senders;
  private final BookingSender bookings;
  private final PaymentForwardingProperties policy;

  Delivery(
      List<PaymentSender> senders, BookingSender bookings, PaymentForwardingProperties policy) {
    this.senders =
        senders.stream().collect(Collectors.toMap(PaymentSender::version, Function.identity()));
    this.bookings = bookings;
    this.policy = policy;
  }

  BookingSender bookingSender() {
    return bookings;
  }

  PaymentSender senderFor(OperaVersion opera) {
    return senders.get(opera);
  }

  PaymentForwardingProperties policy() {
    return policy;
  }
}
