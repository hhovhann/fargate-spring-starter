package am.hhovhann.adapters.paymentsout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class OwsMessagesTest {

  static Stream<Named<String>> unclearAnswers() {
    String success = "<Result resultStatusFlag=\"SUCCESS\"/>";
    return Stream.of(
        named("empty", ""),
        named("not XML", "SUCCESS"),
        named("no result", "<a/>"),
        named("two results", "<a>" + success + success + "</a>"),
        named("no flag", "<a><Result/></a>"),
        named("failed", "<a><Result resultStatusFlag=\"FAIL\"><Text>NO_BILL</Text></Result></a>"),
        named("document type", "<!DOCTYPE a><a>" + success + "</a>"));
  }

  // At a full minute Java leaves the seconds out of the time, and XML does not allow that.
  @Test
  void theHeaderSaysWhoSendsThePaymentAndWhen() {
    OffsetDateTime fullMinute = OffsetDateTime.parse("2026-12-20T09:30:00+01:00");
    Payment payment =
        new Payment("T-1", "DEMO2", "R-1", Amount.of(new BigDecimal("80.00"), "EUR"), null);
    OwsLogin login = new OwsLogin("kiosk-7", "lobby", "secret");

    String message =
        new String(OwsMessages.makePayment(payment, login, fullMinute), StandardCharsets.UTF_8);

    assertThat(message)
        .contains(
            "<OGHeader transactionID=\"T-1\" timeStamp=\"2026-12-20T09:30:00+01:00\"",
            "<Origin entityID=\"kiosk-7\" systemType=\"KIOSK\"/>",
            "<Destination entityID=\"TI\" systemType=\"PMS\"/>",
            "<UserName>lobby</UserName><UserPassword>secret</UserPassword>",
            "PostDate=\"2026-12-20\"");
  }

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("unclearAnswers")
  void anythingButAClearSuccessIsAFailure(String answer) {
    assertThat(OwsMessages.result(answer.getBytes(StandardCharsets.UTF_8)))
        .isEqualTo(PostingResult.FAILED);
  }
}
