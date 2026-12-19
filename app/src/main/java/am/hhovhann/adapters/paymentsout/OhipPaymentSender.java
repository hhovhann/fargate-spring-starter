package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Posts a payment to Opera Cloud. The path and fields follow Oracle's public cashiering API. */
@Component
class OhipPaymentSender implements PaymentSender {

  private static final Logger log = LoggerFactory.getLogger(OhipPaymentSender.class);

  private final RestClient opera;

  OhipPaymentSender(PaymentsOutProperties properties) {
    this.opera = OperaHttp.client(properties.cloudUrl(), properties.timeout());
  }

  @Override
  public OperaVersion version() {
    return OperaVersion.CLOUD;
  }

  @Override
  public PostingResult send(Payment payment) {
    try {
      return opera
          .post()
          .uri(
              "/csh/v1/hotels/{hotel}/reservations/{reservation}/payments",
              payment.hotel(),
              payment.reservation())
          .header("x-hotelid", payment.hotel())
          .contentType(MediaType.APPLICATION_JSON)
          .body(body(payment))
          .exchange((request, response) -> result(payment, response.getStatusCode()));
    } catch (RestClientException e) {
      log.warn(
          "ohip payment failed transactionId={} cause={}",
          payment.transactionId(),
          e.getClass().getSimpleName());
      return PostingResult.FAILED;
    }
  }

  private static Map<String, Object> body(Payment payment) {
    Map<String, Object> amount =
        Map.of(
            "amount", payment.amount().value(),
            "currencyCode", payment.amount().currency().getCurrencyCode());
    return Map.of(
        "criteria",
        Map.of(
            "hotelId", payment.hotel(),
            "postingAmount", amount,
            "postingReference", payment.transactionId()));
  }

  private static PostingResult result(Payment payment, HttpStatusCode status) {
    if (status.isSameCodeAs(HttpStatus.CREATED)) {
      return PostingResult.POSTED;
    }
    // Our own assumption for a reference Opera already has. Oracle does not document it.
    if (status.isSameCodeAs(HttpStatus.CONFLICT)) {
      return PostingResult.ALREADY_POSTED;
    }
    log.warn(
        "ohip payment refused transactionId={} status={}", payment.transactionId(), status.value());
    return PostingResult.FAILED;
  }
}
