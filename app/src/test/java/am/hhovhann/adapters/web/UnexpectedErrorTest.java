package am.hhovhann.adapters.web;

import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import am.hhovhann.core.MessageHistory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.convention.TestBean;

/** An error nobody thought of: the caller learns that it failed, and nothing about the inside. */
@ExtendWith(OutputCaptureExtension.class)
class UnexpectedErrorTest extends IntegrationTest {

  private static final String INSIDE = "select secret from payment";

  @TestBean private MessageHistory history;

  static MessageHistory history() {
    return count -> {
      throw new IllegalStateException(INSIDE);
    };
  }

  @Test
  void showsNothingOfTheInside(CapturedOutput output) {
    ResponseEntity<String> answer =
        http(SUPPORT)
            .get()
            .uri("/api/messages")
            .exchange((sent, got) ->
                ResponseEntity.status(got.getStatusCode()).body(got.bodyTo(String.class)));

    assertThat(answer.getStatusCode().value()).isEqualTo(500);
    assertThat(answer.getBody()).doesNotContain(INSIDE, "IllegalState", "am.hhovhann", "trace");
    assertThat(output)
        .contains("request failed cause=IllegalStateException at=am.hhovhann")
        .doesNotContain(INSIDE);
  }

  @Test
  void aWrongKindOfMessageIsNotMistakenForAMissingKey() {
    ResponseEntity<String> answer =
        http(PAYMENTS)
            .post()
            .uri("/api/payments")
            .contentType(MediaType.TEXT_PLAIN)
            .body("what was sent")
            .exchange((sent, got) ->
                ResponseEntity.status(got.getStatusCode()).body(got.bodyTo(String.class)));

    assertThat(answer.getStatusCode().value()).isEqualTo(415);
    assertThat(answer.getBody()).doesNotContain("what was sent", "/api/payments", "Exception");
  }
}
