package am.hhovhann.core;

import java.time.Duration;
import java.util.Optional;

public interface PaymentStore {

  enum Saved {
    NEW,
    /** We already had exactly this payment. */
    SAME,
    /** We already had another payment with this transaction id. */
    DIFFERENT
  }

  Saved save(Payment payment);

  /**
   * Takes one payment that is due, so that no other copy of the app sends it as well. If we die
   * before reporting a result, it is due again after {@code claimFor}.
   */
  Optional<DuePayment> claimDue(Duration claimFor);

  void posted(String transactionId);

  void retryAfter(String transactionId, Duration pause);

  void giveUp(String transactionId);
}
