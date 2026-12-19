package am.hhovhann.adapters.web;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Payment;
import java.math.BigDecimal;

/** What the payment system sends. Any other field is refused, so card data cannot get in. */
record PaymentRequest(
    String transactionId, String hotel, String reservation, BigDecimal amount, String currency) {

  Payment toPayment() {
    return new Payment(transactionId, hotel, reservation, Amount.of(amount, currency));
  }
}
