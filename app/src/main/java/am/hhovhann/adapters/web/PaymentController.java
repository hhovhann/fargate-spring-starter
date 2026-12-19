package am.hhovhann.adapters.web;

import am.hhovhann.application.PaymentForwarding;
import am.hhovhann.core.PostingResult;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The payment system calls this when a guest has paid. */
@RestController
class PaymentController {

  private final PaymentForwarding forwarding;

  PaymentController(PaymentForwarding forwarding) {
    this.forwarding = forwarding;
  }

  @PostMapping("/api/payments")
  ResponseEntity<Map<String, PostingResult>> receive(@RequestBody PaymentRequest request) {
    PostingResult result = forwarding.forward(request.toPayment());
    HttpStatus status =
        result == PostingResult.FAILED ? HttpStatus.BAD_GATEWAY : HttpStatus.ACCEPTED;
    return ResponseEntity.status(status).body(Map.of("result", result));
  }
}
