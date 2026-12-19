package am.hhovhann.application;

import am.hhovhann.core.Payment;

/** Brings payments to the Opera of their hotel. */
public interface PaymentForwarding {

  /** Saves the payment. It is sent later, so the sender does not wait for Opera. */
  void receive(Payment payment);

  /** Sends every payment that is due. Several copies of the app may do this at the same time. */
  void sendDue();
}
