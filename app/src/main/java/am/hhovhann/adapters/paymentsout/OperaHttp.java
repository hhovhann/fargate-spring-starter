package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** What both ways to Opera have in common: time limits, and a failure is a result. */
final class OperaHttp {

  private static final Logger log = LoggerFactory.getLogger(OperaHttp.class);

  private OperaHttp() {}

  static RestClient client(URI baseUrl, Duration timeout) {
    HttpClient http = HttpClient.newBuilder().connectTimeout(timeout).build();
    JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(http);
    requests.setReadTimeout(timeout);
    return RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
  }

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
