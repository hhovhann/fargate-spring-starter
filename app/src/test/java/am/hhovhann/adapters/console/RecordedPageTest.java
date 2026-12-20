package am.hhovhann.adapters.console;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Booking;
import am.hhovhann.core.Card;
import am.hhovhann.core.CardType;
import am.hhovhann.core.DueBooking;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** The page docs/demo replays recorded lines. Would the app still write them like that today? */
@ExtendWith(OutputCaptureExtension.class)
class RecordedPageTest {

  private static final Pattern LINE = Pattern.compile("\"((?:IN|OUT) .*)\"");
  private static final Pattern SENT_BOOKING =
      Pattern.compile(
          "event=(\\S+) +hotel=(\\S+) reservation=(\\S+) result=(\\S+) attempt=(\\d+)");
  private static final Pattern PAYMENT =
      Pattern.compile(
          "hotel=(\\S+) reservation=(\\S+) amount=(\\S+) (\\S+)"
              + " card=(\\S+) \\*{4} (\\d{4}) approval=(\\S+)");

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
    if (line.startsWith("OUT  PAY   booking")) {
      writeSentBookingAgain(line);
      return;
    }
    if (line.contains("event=")) {
      writeBookingAgain(line);
      return;
    }
    Matcher of = PAYMENT.matcher(line);
    assertThat(of.find()).as(line).isTrue();
    Amount amount = Amount.of(new BigDecimal(of.group(3)), of.group(4));
    Card card = new Card(CardType.valueOf(of.group(5)), of.group(7), of.group(6));
    Payment payment = new Payment("P-1", of.group(1), of.group(2), amount, card);
    if (line.startsWith("IN")) {
      console.paymentReceived(payment);
      return;
    }
    OperaVersion opera = line.startsWith("OUT  OWS") ? OperaVersion.ONPREM : OperaVersion.CLOUD;
    PostingResult result = line.contains("FAILED") ? PostingResult.FAILED : PostingResult.POSTED;
    int attempt = Integer.parseInt(line.substring(line.lastIndexOf('=') + 1));
    console.paymentSent(new DuePayment(payment, attempt), opera, result);
  }

  private void writeSentBookingAgain(String line) {
    Matcher of = SENT_BOOKING.matcher(line);
    assertThat(of.find()).as(line).isTrue();
    Booking booking =
        new Booking(new EventId(Source.OHIP, "e-1"), of.group(1), of.group(2), of.group(3));
    PostingResult result = "SENT".equals(of.group(4)) ? PostingResult.POSTED : PostingResult.FAILED;
    console.bookingSent(new DueBooking(booking, Integer.parseInt(of.group(5))), result);
  }

  private void writeBookingAgain(String line) {
    String reservation = line.substring(line.lastIndexOf('=') + 1);
    boolean old = line.contains("OXI");
    EventId id = new EventId(old ? Source.OXI : Source.OHIP, "e-1");
    console.bookingReceived(
        new Booking(id, "NEW_RESERVATION", old ? "DEMO2" : "DEMO1", reservation));
  }
}
