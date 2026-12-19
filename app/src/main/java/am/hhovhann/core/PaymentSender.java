package am.hhovhann.core;

/** Sends payments to one version of Opera. */
public interface PaymentSender {

  OperaVersion version();

  /** Never throws when Opera is down: that is the result {@link PostingResult#FAILED}. */
  PostingResult send(Payment payment);
}
