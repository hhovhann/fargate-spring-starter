package am.hhovhann;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Calls the payment endpoint the way the payment system does. */
public final class PaymentCalls {

  public record Answer(int status, String body) {}

  private PaymentCalls() {}

  public static String payment(String transactionId, String hotel, String more) {
    return """
    {"transactionId":"%s","hotel":"%s","reservation":"R-1001","amount":120.00,"currency":"EUR"%s}\
    """
        .formatted(transactionId, hotel, more);
  }

  public static String card(String type, String approvalCode) {
    return ",\"card\":{\"type\":\"%s\",\"approvalCode\":\"%s\"}".formatted(type, approvalCode);
  }

  public static String card(String type, String approvalCode, String lastFour) {
    return card(type, approvalCode).replace("}", ",\"lastFour\":\"" + lastFour + "\"}");
  }

  public static Answer send(RestClient http, String json) {
    return http.post()
        .uri("/api/payments")
        .contentType(MediaType.APPLICATION_JSON)
        .body(json)
        .exchange((request, response) ->
            new Answer(response.getStatusCode().value(), response.bodyTo(String.class)));
  }
}
