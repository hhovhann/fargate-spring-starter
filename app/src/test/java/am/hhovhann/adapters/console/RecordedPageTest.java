package am.hhovhann.adapters.console;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Booking;
import am.hhovhann.core.Card;
import am.hhovhann.core.CardType;
import am.hhovhann.core.DuePayment;
import am.hhovhann.core.EventId;
import am.hhovhann.core.OperaVersion;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import am.hhovhann.core.Source;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** The page docs/demo replays recorded lines. Would the app still write them like that today? */
@ExtendWith(OutputCaptureExtension.class)
class RecordedPageTest {

  private static final Pattern LINE = Pattern.compile("\"((?:IN|OUT) .*)\"");
  private static final Pattern RESERVATION = Pattern.compile("reservation=(R-\\d+)");

  private final LogMessageConsole console = new LogMessageConsole(new SimpleMeterRegistry());

  @Test
  void theAppWritesEveryRecordedLineTheSameWay(CapturedOutput output) throws IOException {
    List<String> recorded =
        LINE.matcher(Files.readString(Path.of("../docs/demo/recorded.js")))
            .results()
            .map(found -> found.group(1))
            .toList();

    recorded.forEach(this::writeAgain);

    assertThat(recorded).hasSizeGreaterThan(5);
    assertThat(output.toString()).contains(recorded);
  }

  private void writeAgain(String line) {
    String reservation =
        RESERVATION.matcher(line).results().map(found -> found.group(1)).findFirst().orElseThrow();
    Payment payment =
        new Payment(
            "P-1",
            "DEMO1",
            reservation,
            Amount.of(new BigDecimal("120.00"), "EUR"),
            line.contains("card=") ? new Card(CardType.VISA, "A12345", "1234") : null);
    if (line.contains("event=")) {
      console.bookingReceived(
          line.contains("OXI")
              ? new Booking(new EventId(Source.OXI, "e-1"), "NEW_RESERVATION", "DEMO2", reservation)
              : new Booking(
                  new EventId(Source.OHIP, "e-1"), "NEW_RESERVATION", "DEMO1", reservation));
    } else if (line.startsWith("IN")) {
      console.paymentReceived(payment);
    } else {
      PostingResult result = line.contains("FAILED") ? PostingResult.FAILED : PostingResult.POSTED;
      int attempt = Integer.parseInt(line.substring(line.lastIndexOf('=') + 1));
      console.paymentSent(new DuePayment(payment, attempt), OperaVersion.CLOUD, result);
    }
  }
}
