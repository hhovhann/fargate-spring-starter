package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.fakeopera.FakeEvent;
import am.hhovhann.fakeopera.FakeOperaCloud;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** The whole way: Opera Cloud sends an event, the running app prints one line. */
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class OhipBookingPrintTest extends IntegrationTest {

  private static FakeOperaCloud opera;

  @DynamicPropertySource
  static void useTheFake(DynamicPropertyRegistry settings) throws InterruptedException {
    opera = new FakeOperaCloud(0).startAndWait();
    settings.add("app.ohip.url", () -> "ws://localhost:" + opera.getPort());
  }

  @Test
  void printsOneLineWithoutGuestOrCardData(CapturedOutput output) {
    await().until(opera::hasSubscriber);

    opera.publish(new FakeEvent("UPDATE_RESERVATION", "DEMO1", "R-1001"));

    String line = "IN   OHIP  event=UPDATE_RESERVATION hotel=DEMO1 reservation=R-1001";
    await().untilAsserted(() -> assertThat(output).containsOnlyOnce(line));
    assertThat(output).doesNotContain(FakeOperaCloud.GUEST_NAME, FakeOperaCloud.CARD_NUMBER);
  }
}
