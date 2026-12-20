package am.hhovhann.core;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CardTest {

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"A12345", "001234", "AB", "ABCDE12345"})
  void takesAnApprovalCode(String code) {
    assertThatCode(() -> new Card(CardType.VISA, code)).doesNotThrowAnyException();
  }

  // The shortest card numbers have 12 digits.
  @ParameterizedTest(name = "[{index}] {0}")
  @NullSource
  @ValueSource(
      strings = {"", "A", "411111111111", "4111111111111111", "4111 1111", "A1\nOUT", "<A/>"})
  void refusesWhatCouldBeACardNumberOrAFakeLine(String code) {
    assertThatThrownBy(() -> new Card(CardType.VISA, code))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageContaining("card.approvalCode");
  }

  @Test
  void refusesACardWithoutAType() {
    assertThatThrownBy(() -> new Card(null, "A12345"))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageContaining("card.type");
  }
}
