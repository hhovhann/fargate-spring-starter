package am.hhovhann.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import am.hhovhann.IntegrationTest;
import am.hhovhann.Together;
import am.hhovhann.core.Booking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.Source;
import am.hhovhann.core.StreamPosition;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessException;

@ExtendWith(OutputCaptureExtension.class)
class BookingIntakeTest extends IntegrationTest {

  private static final String TOO_LONG = "9".repeat(65);

  @Autowired private BookingIntake intake;

  private final String eventId = UUID.randomUUID().toString();
  private final String chain = "CHAIN-" + eventId.substring(0, 8);

  @Test
  void savesTheBookingAndThePositionTogether() {
    intake.receive(booking(eventId), new StreamPosition(chain, "007"));

    assertThat(saved(eventId)).isEqualTo(1);
    assertThat(intake.lastPosition(chain)).contains("007");
  }

  @Test
  void savesNoBookingWhenThePositionCannotBeSaved(CapturedOutput output) {
    assertThatThrownBy(() -> intake.receive(booking(eventId), new StreamPosition(chain, TOO_LONG)))
        .isInstanceOf(DataAccessException.class);

    assertThat(saved(eventId)).isZero();
    assertThat(output).doesNotContain("IN   ");
  }

  @Test
  void theSameEventAtTheSameMomentIsOneBooking(CapturedOutput output) throws Exception {
    Together.run(
        8,
        () -> {
          intake.receive(booking(eventId), new StreamPosition(chain, "1"));
          return null;
        });

    assertThat(saved(eventId)).isEqualTo(1);
    assertThat(output).containsOnlyOnce("IN   OHIP");
  }

  @Test
  void idsThatDifferOnlyInUpperCaseAreDifferentEvents() {
    intake.receive(booking("a" + eventId));
    intake.receive(booking("A" + eventId));

    assertThat(saved("a" + eventId)).isEqualTo(1);
    assertThat(saved("A" + eventId)).isEqualTo(1);
  }

  private int saved(String id) {
    return jdbc.sql("select count(*) from booking where event_id = :id")
        .param("id", id)
        .query(Integer.class)
        .single();
  }

  private static Booking booking(String id) {
    return new Booking(new EventId(Source.OHIP, id), "NEW_RESERVATION", "DEMO1", "R-1");
  }
}
