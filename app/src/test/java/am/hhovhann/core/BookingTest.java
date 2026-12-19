package am.hhovhann.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class BookingTest {

  @Test
  void keepsTheFourFacts() {
    Booking booking = new Booking(Source.OHIP, "NEW_RESERVATION", "DEMO1", "R-1001");

    assertThat(booking.source()).isEqualTo(Source.OHIP);
    assertThat(booking.event()).isEqualTo("NEW_RESERVATION");
    assertThat(booking.hotel()).isEqualTo("DEMO1");
    assertThat(booking.reservation()).isEqualTo("R-1001");
  }

  @ParameterizedTest(name = "[{index}] refused: {0}")
  @NullSource
  @ValueSource(
      strings = {
        "",
        " ",
        "R-1\nOUT  OHIP  payment",
        "R-1\r",
        "R-1\u001b[2J",
        "R-1\u2028x",
        "<R-1>"
      })
  void refusesValuesThatAreNotPlainIdentifiers(String reservation) {
    assertThatThrownBy(() -> new Booking(Source.OXI, "NEW_RESERVATION", "DEMO1", reservation))
        .isInstanceOf(InvalidBookingException.class)
        .hasMessage("The field 'reservation' is missing or not allowed");
  }

  @Test
  void acceptsTheLongestValueAndRefusesOneMore() {
    String longest = "R".repeat(64);

    assertThat(new Booking(Source.OXI, "E", "H", longest).reservation()).isEqualTo(longest);
    assertThatThrownBy(() -> new Booking(Source.OXI, "E", "H", longest + "R"))
        .isInstanceOf(InvalidBookingException.class);
  }
}
