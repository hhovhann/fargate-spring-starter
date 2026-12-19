package am.hhovhann.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AmountTest {

  @ParameterizedTest(name = "[{index}] {0} {1} is written as {2}")
  @CsvSource({
    "120, EUR, 120.00 EUR",
    "120.5, EUR, 120.50 EUR",
    "0.01, EUR, 0.01 EUR",
    "500, JPY, 500 JPY",
    "1.234, OMR, 1.234 OMR",
    "1E+3, EUR, 1000.00 EUR",
    "999999999999.99, EUR, 999999999999.99 EUR"
  })
  void usesTheDecimalsOfTheCurrency(BigDecimal value, String currency, String written) {
    assertThat(Amount.of(value, currency)).hasToString(written);
  }

  @ParameterizedTest(name = "[{index}] {0} {1}: {2} refused")
  @CsvSource({
    "0, EUR, amount",
    "-1, EUR, amount",
    "1.001, EUR, amount",
    "1.5, JPY, amount",
    "1000000000000, EUR, amount",
    "1E+999999999, EUR, amount",
    "1, EURO, currency",
    "1, eur, currency",
    "1, XXX, currency",
    "1, '', currency"
  })
  void refusesWhatIsNotRealMoney(BigDecimal value, String currency, String field) {
    assertThatThrownBy(() -> Amount.of(value, currency))
        .isInstanceOfSatisfying(
            InvalidFieldException.class, e -> assertThat(e.field()).isEqualTo(field));
  }

  @Test
  void refusesMissingValues() {
    assertThatThrownBy(() -> Amount.of(null, "EUR")).isInstanceOf(InvalidFieldException.class);
    assertThatThrownBy(() -> Amount.of(BigDecimal.ONE, null))
        .isInstanceOf(InvalidFieldException.class);
  }
}
