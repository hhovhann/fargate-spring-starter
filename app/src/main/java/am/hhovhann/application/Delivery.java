package am.hhovhann.application;

import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.PaymentSender;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** How payments leave: which sender serves which Opera, and how often we try. */
@Component
class Delivery {

  private final Map<OperaVersion, PaymentSender> senders;
  private final PaymentForwardingProperties policy;

  Delivery(List<PaymentSender> senders, PaymentForwardingProperties policy) {
    this.senders =
        senders.stream().collect(Collectors.toMap(PaymentSender::version, Function.identity()));
    this.policy = policy;
  }

  PaymentSender senderFor(OperaVersion opera) {
    return senders.get(opera);
  }

  PaymentForwardingProperties policy() {
    return policy;
  }
}
