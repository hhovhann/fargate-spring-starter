package am.hhovhann.adapters.web;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Card;
import am.hhovhann.core.Payment;
import java.math.BigDecimal;

/** What the payment system sends. Any other field is refused, so a card number cannot get in. */
record PaymentRequest(
    String transactionId,
    String hotel,
    String reservation,
    BigDecimal amount,
    String currency,
    Card card) {

  Payment toPayment() {
    return new Payment(transactionId, hotel, reservation, Amount.of(amount, currency), card);
  }
}
