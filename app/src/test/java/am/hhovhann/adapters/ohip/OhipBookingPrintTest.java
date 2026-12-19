package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.fakeopera.FakeEvent;
import am.hhovhann.fakeopera.FakeOperaCloud;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The whole way: Opera Cloud sends an event, the running app saves it and prints one line. */
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class OhipBookingPrintTest extends IntegrationTest {

  private static FakeOperaCloud opera;

  @Autowired private OhipListener listener;
  @Autowired private MeterRegistry numbers;

  @DynamicPropertySource
  static void useTheFake(DynamicPropertyRegistry settings) throws InterruptedException {
    opera = new FakeOperaCloud(0).startAndWait();
    settings.add("app.ohip.url", () -> "ws://localhost:" + opera.getPort());
    settings.add("app.ohip.chain", () -> "DEMO");
  }

  @Test
  void printsOneLineWithoutGuestOrCardData(CapturedOutput output) {
    await().until(opera::hasSubscriber);

    opera.publish(new FakeEvent("UPDATE_RESERVATION", "DEMO1", "R-1001"));
    opera.repeatLast();
    opera.publish(new FakeEvent("UPDATE_RESERVATION", "DEMO1", "R-1002"));

    awaitLine(output, "R-1002");
    assertThat(output)
        .containsOnlyOnce("IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001")
        .doesNotContain(FakeOperaCloud.GUEST_NAME, FakeOperaCloud.CARD_NUMBER);
    assertThat(isStoredAnywhere("R-1001")).isTrue();
    assertThat(isStoredAnywhere(FakeOperaCloud.GUEST_NAME)).isFalse();
    assertThat(isStoredAnywhere(FakeOperaCloud.CARD_NUMBER)).isFalse();
  }

  @Test
  void printsWhatItMissedWhileItWasDown(CapturedOutput output) {
    await().until(opera::hasSubscriber);
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-2001"));
    awaitLine(output, "R-2001");

    listener.stop();
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-2002"));
    opera.publish(new FakeEvent("NEW_RESERVATION", "DEMO1", "R-2003"));
    listener.start();

    awaitLine(output, "R-2003");
    assertThat(output)
        .containsOnlyOnce("reservation=R-2001")
        .containsOnlyOnce("reservation=R-2002");
  }

  @Test
  void saysWhetherItIsConnected() {
    await().untilAsserted(() -> assertThat(connected()).isEqualTo(1));

    listener.stop();
    assertThat(connected()).isZero();

    listener.start();
    await().untilAsserted(() -> assertThat(connected()).isEqualTo(1));
  }

  private double connected() {
    return numbers.get("opera.cloud.connected").gauge().value();
  }

  private static void awaitLine(CapturedOutput output, String reservation) {
    await().untilAsserted(() -> assertThat(output).containsOnlyOnce("reservation=" + reservation));
  }
}
