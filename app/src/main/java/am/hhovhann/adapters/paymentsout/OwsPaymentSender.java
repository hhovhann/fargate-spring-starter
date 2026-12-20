package am.hhovhann.adapters.paymentsout;

import am.hhovhann.adapters.Http;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentSender;
import am.hhovhann.core.PostingResult;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Posts a payment to Opera 5.6 through its web service (OWS). */
@Component
class OwsPaymentSender implements PaymentSender {

  private static final MediaType XML = new MediaType(MediaType.TEXT_XML, StandardCharsets.UTF_8);

  private final RestClient opera;
  private final OwsLogin login;

  OwsPaymentSender(PaymentsOutProperties properties) {
    this.opera = Http.client(properties.onpremUrl(), properties.timeout());
    this.login = properties.onpremLogin();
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
                    .contentType(XML)
                    .body(OwsMessages.makePayment(payment, login, OffsetDateTime.now()))
                    .retrieve()
                    .body(byte[].class)));
  }
}
