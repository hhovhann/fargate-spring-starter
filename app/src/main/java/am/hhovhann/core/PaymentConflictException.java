package am.hhovhann.core;

/** The transaction id was used before, for another payment. */
public class PaymentConflictException extends RuntimeException {

  public PaymentConflictException() {
    super("This transactionId belongs to another payment");
  }
}
