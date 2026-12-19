package am.hhovhann.adapters.onprem;

import am.hhovhann.application.BookingIntake;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Opera 5.6 posts its bookings here, like a webhook. */
@RestController
class OnPremBookingController {

  private final OxiBookingReader reader;
  private final BookingIntake intake;
  private final int maxBytes;

  OnPremBookingController(
      OxiBookingReader reader, BookingIntake intake, OnPremProperties properties) {
    this.reader = reader;
    this.intake = intake;
    this.maxBytes = Math.toIntExact(properties.maxMessageSize().toBytes());
  }

  @PostMapping(
      path = "/opera/onprem/bookings",
      consumes = {MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE})
  @RequestBody(content = @Content(schema = @Schema(implementation = OxiMessage.class)))
  void receive(InputStream body) throws IOException {
    // One byte more than allowed is enough to know that the message is too large.
    byte[] xml = body.readNBytes(maxBytes + 1);
    if (xml.length > maxBytes) {
      throw new MessageTooLargeException();
    }
    intake.receive(reader.read(xml));
  }

  @ExceptionHandler
  ProblemDetail unreadable(UnreadableMessageException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail tooLarge(MessageTooLargeException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, e.getMessage());
  }
}
