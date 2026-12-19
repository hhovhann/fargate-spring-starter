package am.hhovhann.adapters.web;

import am.hhovhann.application.PaymentForwarding;
import am.hhovhann.core.Payment;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The payment system calls this when a guest has paid. */
@RestController
class PaymentController {

  private final PaymentForwarding forwarding;

  PaymentController(PaymentForwarding forwarding) {
    this.forwarding = forwarding;
  }

  @PostMapping("/api/payments")
  @ResponseStatus(HttpStatus.ACCEPTED)
  Map<String, String> receive(@RequestBody PaymentRequest request) {
    Payment payment = request.toPayment();
    forwarding.receive(payment);
    return Map.of("transactionId", payment.transactionId());
  }
}
