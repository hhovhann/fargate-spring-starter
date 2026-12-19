package am.hhovhann.adapters.paymentsout;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Named.named;

import am.hhovhann.core.PostingResult;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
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

  @ParameterizedTest(name = "[{index}] {0}")
  @MethodSource("unclearAnswers")
  void anythingButAClearSuccessIsAFailure(String answer) {
    assertThat(OwsMessages.result(answer.getBytes(StandardCharsets.UTF_8)))
        .isEqualTo(PostingResult.FAILED);
  }
}
