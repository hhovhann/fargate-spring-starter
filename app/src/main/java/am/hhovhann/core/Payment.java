package am.hhovhann.core;

import java.util.Objects;

/**
 * A payment the guest has made. It never holds a card number.
 *
 * @param transactionId the idempotency key: the same id always means the same payment
 * @param card null when the guest has paid without one, for example by bank transfer
 */
public record Payment(
    String transactionId, String hotel, String reservation, Amount amount, Card card) {

  public Payment {
    Identifiers.requireAllowed("transactionId", transactionId);
    Identifiers.requireAllowed("hotel", hotel);
    Identifiers.requireAllowed("reservation", reservation);
    Objects.requireNonNull(amount, "amount");
  }
}
