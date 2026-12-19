package am.hhovhann.core;

import java.util.Objects;

/**
 * A payment the guest has made. It holds no card data.
 *
 * @param transactionId the idempotency key: the same id always means the same payment
 */
public record Payment(String transactionId, String hotel, String reservation, Amount amount) {

  public Payment {
    Identifiers.requireAllowed("transactionId", transactionId);
    Identifiers.requireAllowed("hotel", hotel);
    Identifiers.requireAllowed("reservation", reservation);
    Objects.requireNonNull(amount, "amount");
  }
}
