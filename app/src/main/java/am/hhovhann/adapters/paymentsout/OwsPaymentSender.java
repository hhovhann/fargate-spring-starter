package am.hhovhann.adapters.paymentsout;

import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.time.LocalDate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Posts a payment to Opera 5.6 through its web service (OWS). */
@Component
class OwsPaymentSender implements PaymentSender {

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
    return OperaHttp.attempt(
        payment,
        () ->
            OwsMessages.result(
                opera
                    .post()
                    .uri("/ResvAdvanced.asmx")
                    .header("SOAPAction", "\"" + OwsMessages.ACTION + "\"")
                    .contentType(MediaType.TEXT_XML)
                    .body(OwsMessages.makePayment(payment, LocalDate.now()))
                    .retrieve()
                    .body(byte[].class)));
  }
}
