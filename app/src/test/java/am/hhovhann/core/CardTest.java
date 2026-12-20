package am.hhovhann.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CardTest {

  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(strings = {"A12345", "001234", "AB", "ABCDE12345"})
  void takesAnApprovalCode(String code) {
    assertThatCode(() -> new Card(CardType.VISA, code, null)).doesNotThrowAnyException();
  }

  // The shortest card numbers have 12 digits.
  @ParameterizedTest(name = "[{index}] {0}")
  @NullSource
  @ValueSource(
      strings = {"", "A", "411111111111", "4111111111111111", "4111 1111", "A1\nOUT", "<A/>"})
  void refusesWhatCouldBeACardNumberOrAFakeLine(String code) {
    assertThatThrownBy(() -> new Card(CardType.VISA, code, null))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageContaining("card.approvalCode");
  }

  @ParameterizedTest(name = "[{index}] {0} is shown as {1}")
  @CsvSource({"1234, VISA **** 1234", "0042, VISA **** 0042", ", VISA"})
  void showsTheLastFourDigitsLikeAReceipt(String lastFour, String shown) {
    assertThat(new Card(CardType.VISA, "A12345", lastFour).shown()).isEqualTo(shown);
  }

  // The last one has four digits as well, but not the ones Opera knows.
  @ParameterizedTest(name = "[{index}] {0}")
  @ValueSource(
      strings = {
        "",
        "123",
        "12345",
        "4111111111111111",
        "12a4",
        "12 4",
        "123\n",
        "\u0661\u0662\u0663\u0664"
      })
  void refusesAnythingButFourDigits(String lastFour) {
    assertThatThrownBy(() -> new Card(CardType.VISA, "A12345", lastFour))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageContaining("card.lastFour");
  }

  @Test
  void refusesACardWithoutAType() {
    assertThatThrownBy(() -> new Card(null, "A12345", null))
        .isInstanceOf(InvalidFieldException.class)
        .hasMessageContaining("card.type");
  }
}
