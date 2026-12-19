package am.hhovhann.adapters.onprem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.IntegrationTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;

@ExtendWith(OutputCaptureExtension.class)
class OnPremBookingApiTest extends IntegrationTest {

  private static final String PRINTED = "IN   OXI";
  private static final String GUEST = "Sample Guest";
  private static final String CARD = "4111111111111111";

  @Test
  void printsOneLineForABooking(CapturedOutput output) {
    assertThat(send(booking("<Reference>R-2001</Reference>"))).isEqualTo(200);

    assertThat(output)
        .containsOnlyOnce("IN   OXI   event=NEW_RESERVATION    hotel=DEMO2 reservation=R-2001");
  }

  @Test
  void theSameBookingAgainIsAcceptedButPrintedOnce(CapturedOutput output) {
    String xml = booking("<Reference>R-2003</Reference>");

    assertThat(send(xml)).isEqualTo(200);
    assertThat(send(xml)).isEqualTo(200);

    assertThat(output).containsOnlyOnce("reservation=R-2003");
  }

  static Stream<Named<String>> refusedMessages() {
    return Stream.of(
        named("empty", ""),
        named("not XML", "R-2001"),
        named("cut off", "<Envelope><ReservationEvent><Type>" + GUEST + CARD),
        named(
            "entities that grow",
            "<!DOCTYPE a [<!ENTITY b \"bb\">]>" + booking("<Reference>&b;</Reference>")),
        named("document type", "<!DOCTYPE a>" + booking("<Reference>R-1</Reference>")),
        named("no reservation", booking("")),
        named("two reservations", booking("<Reference>R-1</Reference><Reference>R-2</Reference>")),
        named("line break", booking("<Reference>R-1\nIN   OXI   fake</Reference>")));
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("refusedMessages")
  void refusesABadMessageAndPrintsNoneOfIt(String xml, CapturedOutput output) {
    assertThat(send(xml)).isEqualTo(400);

    assertThat(output).doesNotContain(PRINTED, GUEST, CARD);
  }

  @Test
  void neverReadsAFileNamedInTheMessage(@TempDir Path folder, CapturedOutput output)
      throws IOException {
    Path secret = Files.writeString(folder.resolve("secret.txt"), "R-SECRET");
    String xml =
        "<!DOCTYPE a [<!ENTITY file SYSTEM \"%s\">]>".formatted(secret.toUri())
            + booking("<Reference>&file;</Reference>");

    assertThat(send(xml)).isEqualTo(400);

    assertThat(output).doesNotContain("R-SECRET");
  }

  @Test
  void refusesAMessageOverTheLimit(CapturedOutput output) {
    String tooLarge = booking("<Reference>R-2001</Reference><Note>" + "x".repeat(2048) + "</Note>");

    assertThat(send(tooLarge)).isEqualTo(413);

    assertThat(output).doesNotContain(PRINTED);
  }

  @Test
  void printsNoGuestOrCardData(CapturedOutput output) {
    String privateData = "<Guest>" + GUEST + "</Guest><CardNumber>" + CARD + "</CardNumber>";

    assertThat(send(booking("<Reference>R-2002</Reference>" + privateData))).isEqualTo(200);

    assertThat(output).contains("reservation=R-2002").doesNotContain(GUEST, CARD);
    assertThat(isStoredAnywhere("R-2002")).isTrue();
    assertThat(isStoredAnywhere(GUEST)).isFalse();
    assertThat(isStoredAnywhere(CARD)).isFalse();
  }

  private static String booking(String content) {
    return """
    <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body>
    <ReservationEvent><EventId>%s</EventId><Type>NEW_RESERVATION</Type>
        <HotelCode>DEMO2</HotelCode>%s</ReservationEvent>
    </soap:Body></soap:Envelope>\
    """
        .formatted(UUID.randomUUID(), content);
  }

  private int send(String xml) {
    return http(OPERA)
        .post()
        .uri("/opera/onprem/bookings")
        .contentType(MediaType.TEXT_XML)
        .body(xml)
        .exchange((request, response) -> response.getStatusCode().value());
  }
}
