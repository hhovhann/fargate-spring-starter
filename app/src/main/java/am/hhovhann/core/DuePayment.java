package am.hhovhann.core;

/**
 * A payment that has to be sent now.
 *
 * @param attempt 1 for the first time
 */
public record DuePayment(Payment payment, int attempt) {}
