package am.hhovhann.application;

import am.hhovhann.core.HotelDirectory;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class PaymentForwardingService implements PaymentForwarding {

  private static final Logger log = LoggerFactory.getLogger(PaymentForwardingService.class);

  private final HotelDirectory hotels;
  private final Map<OperaVersion, PaymentSender> senders;
  private final MessageConsole console;

  PaymentForwardingService(
      HotelDirectory hotels, List<PaymentSender> senders, MessageConsole console) {
    this.hotels = hotels;
    this.senders =
        senders.stream().collect(Collectors.toMap(PaymentSender::version, Function.identity()));
    this.console = console;
  }

  @Override
  public PostingResult forward(Payment payment) {
    log.debug("forward(transactionId={}, hotel={})", payment.transactionId(), payment.hotel());
    OperaVersion opera = hotels.operaOf(payment.hotel());
    console.paymentReceived(payment);
    PostingResult result = senders.get(opera).send(payment);
    console.paymentSent(payment, opera, result);
    return result;
  }
}
