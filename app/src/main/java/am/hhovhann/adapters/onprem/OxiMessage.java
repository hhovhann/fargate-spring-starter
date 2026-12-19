package am.hhovhann.adapters.onprem;

import io.swagger.v3.oas.annotations.media.Schema;

/** Only describes the XML on the API page. {@link OxiBookingReader} reads the real message. */
@Schema(name = "Envelope")
record OxiMessage(@Schema(name = "ReservationEvent") Event event) {

  @Schema(name = "ReservationEvent")
  record Event(
      @Schema(name = "EventId", description = "The same event again is accepted once") String id,
      @Schema(name = "Type", example = "NEW_RESERVATION") String type,
      @Schema(name = "HotelCode") String hotel,
      @Schema(name = "Reference", description = "The reservation") String reservation) {}
}
