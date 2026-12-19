package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Posts a payment to Opera 5.6 through its web service (OWS). */
@Component
class OwsPaymentSender implements PaymentSender {

  private static final Logger log = LoggerFactory.getLogger(OwsPaymentSender.class);

  private final RestClient opera;

  OwsPaymentSender(PaymentsOutProperties properties) {
    this.opera = OperaHttp.client(properties.onpremUrl(), properties.timeout());
  }

  @Override
  public OperaVersion version() {
    return OperaVersion.ONPREM;
  }

  @Override
  public PostingResult send(Payment payment) {
    PostingResult result = PostingResult.FAILED;
    String cause = "refused";
    try {
      byte[] answer =
          opera
              .post()
              .uri("/ResvAdvanced.asmx")
              .header("SOAPAction", "\"" + OwsMessages.ACTION + "\"")
              .contentType(MediaType.TEXT_XML)
              .body(OwsMessages.makePayment(payment, LocalDate.now()))
              .retrieve()
              .body(byte[].class);
      result = answer == null ? PostingResult.FAILED : OwsMessages.result(answer);
    } catch (RestClientException e) {
      cause = e.getClass().getSimpleName();
    }
    if (result == PostingResult.FAILED) {
      log.warn("ows payment failed transactionId={} cause={}", payment.transactionId(), cause);
    }
    return result;
  }
}
