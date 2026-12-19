package am.hhovhann.application;

import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;

/** Brings a payment to the Opera of its hotel. */
public interface PaymentForwarding {

  PostingResult forward(Payment payment);
}
