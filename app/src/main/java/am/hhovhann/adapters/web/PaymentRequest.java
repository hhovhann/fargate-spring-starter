package am.hhovhann.adapters.web;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Card;
import am.hhovhann.core.InvalidFieldException;
import am.hhovhann.core.Payment;
import java.math.BigDecimal;
import java.util.regex.Pattern;

/** What the payment system sends. Any other field is refused, so a card number cannot get in. */
record PaymentRequest(
    String transactionId,
    String hotel,
    String reservation,
    BigDecimal amount,
    String currency,
    Card card) {

  // 13 digits in a row, or 4-4-4-4 and 4-6-5 as printed on a card. A UUID never looks like that.
  // No checksum: it would refuse one harmless long id in ten, and nobody would know why.
  private static final Pattern CARD_NUMBER =
      Pattern.compile(
          "[0-9]{13}|(?<![A-Za-z0-9])[0-9]{4}[^A-Za-z0-9]"
              + "((?:[0-9]{4}[^A-Za-z0-9]){2}[0-9]{4}|[0-9]{6}[^A-Za-z0-9][0-9]{5})(?![A-Za-z0-9])");

  // Checked here and not in the core: a payment that was saved earlier must still go out.
  Payment toPayment() {
    refuseCardNumber("transactionId", transactionId);
    refuseCardNumber("reservation", reservation);
    return new Payment(transactionId, hotel, reservation, Amount.of(amount, currency), card);
  }

  private static void refuseCardNumber(String field, String value) {
    if (value != null && CARD_NUMBER.matcher(value).find()) {
      throw new InvalidFieldException(field);
    }
  }
}
