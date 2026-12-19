package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.Amount;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Posts a payment to Opera Cloud. The path and fields follow Oracle's public cashiering API. */
@Component
class OhipPaymentSender implements PaymentSender {

  private static final String PATH = "/csh/v1/hotels/{hotel}/reservations/{reservation}/payments";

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
    return OperaHttp.attempt(
        payment,
        () ->
            opera
                .post()
                .uri(PATH, payment.hotel(), payment.reservation())
                .header("x-hotelid", payment.hotel())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body(payment))
                .exchange((request, response) -> result(response.getStatusCode())));
  }

  private static Map<String, Object> body(Payment payment) {
    Amount amount = payment.amount();
    Map<String, Object> money =
        Map.of("amount", amount.value(), "currencyCode", amount.currency().getCurrencyCode());
    Map<String, Object> criteria =
        Map.of(
            "hotelId", payment.hotel(),
            "postingAmount", money,
            "postingReference", payment.transactionId());
    return Map.of("criteria", criteria);
  }

  private static PostingResult result(HttpStatusCode status) {
    return switch (status.value()) {
      case 201 -> PostingResult.POSTED;
      // Our own assumption for a reference Opera already has. Oracle does not document it.
      case 409 -> PostingResult.ALREADY_POSTED;
      default -> PostingResult.FAILED;
    };
  }
}
