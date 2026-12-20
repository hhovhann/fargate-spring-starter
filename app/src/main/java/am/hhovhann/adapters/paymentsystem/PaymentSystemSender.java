package am.hhovhann.adapters.paymentsystem;

import am.hhovhann.adapters.Http;
import am.hhovhann.core.Booking;
import am.hhovhann.core.BookingSender;
import am.hhovhann.core.PostingResult;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Passes each booking on to the payment system, which asks the guest to pay. */
@Component
class PaymentSystemSender implements BookingSender {

  private static final Logger log = LoggerFactory.getLogger(PaymentSystemSender.class);

  private final RestClient paymentSystem;

  PaymentSystemSender(PaymentSystemProperties properties) {
    this.paymentSystem =
        Http.client(properties.url(), properties.timeout())
            .mutate()
            .defaultHeader("X-Api-Key", properties.key())
            .build();
  }

  @Override
  public PostingResult send(Booking booking) {
    // Only the facts: the payment system asks Opera for the rest, and the guest's data stays there.
    Map<String, String> facts =
        Map.of(
            "eventId", booking.id().value(),
            "source", booking.id().source().name(),
            "event", booking.event(),
            "hotel", booking.hotel(),
            "reservation", booking.reservation());
    try {
      // Any answer from 200 to 299 is a yes. Everything else ends in the catch, with its reason.
      paymentSystem
          .post()
          .uri("/bookings")
          .contentType(MediaType.APPLICATION_JSON)
          .body(facts)
          .retrieve()
          .toBodilessEntity();
      return PostingResult.POSTED;
    } catch (RestClientException e) {
      log.warn(
          "payment system took no booking eventId={} cause={}",
          booking.id().value(),
          e.getClass().getSimpleName());
      return PostingResult.FAILED;
    }
  }
}
