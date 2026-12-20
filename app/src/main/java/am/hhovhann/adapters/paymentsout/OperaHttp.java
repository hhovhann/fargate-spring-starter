package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClientException;

/** What both ways to Opera have in common: a failure is a result. */
final class OperaHttp {

  private static final Logger log = LoggerFactory.getLogger(OperaHttp.class);

  private OperaHttp() {}

  static PostingResult attempt(Payment payment, Supplier<PostingResult> call) {
    PostingResult result = PostingResult.FAILED;
    String cause = "refused";
    try {
      result = call.get();
    } catch (RestClientException e) {
      cause = e.getClass().getSimpleName();
    }
    if (result == PostingResult.FAILED) {
      log.warn("opera took no payment transactionId={} cause={}", payment.transactionId(), cause);
    }
    return result;
  }
}
