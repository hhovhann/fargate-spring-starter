package am.hhovhann.core;

import java.time.Instant;

/**
 * One line of the overview.
 *
 * @param type BOOKING or PAYMENT
 * @param id the event id of a booking, the transaction id of a payment
 * @param state the event of a booking and how far it is, or how far a payment is
 */
public record SavedMessage(
    Instant receivedAt, String type, String id, String hotel, String reservation, String state) {}
