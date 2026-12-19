package am.hhovhann.core;

import java.math.BigDecimal;
import java.util.Currency;

/** Money above zero, written with exactly the decimals of its currency: 120.00 EUR, 500 JPY. */
public record Amount(BigDecimal value, Currency currency) {

  // Also keeps a number like 1E+999999 from being written out in full.
  private static final int MAX_INTEGER_DIGITS = 12;

  public Amount {
    int decimals = currency.getDefaultFractionDigits();
    if (value == null
        || value.signum() <= 0
        || value.scale() > decimals
        || value.precision() - (long) value.scale() > MAX_INTEGER_DIGITS) {
      throw new InvalidFieldException("amount");
    }
    value = value.setScale(decimals);
  }

  public static Amount of(BigDecimal value, String currencyCode) {
    return new Amount(value, currency(currencyCode));
  }

  private static Currency currency(String code) {
    try {
      Currency currency = Currency.getInstance(code);
      // Codes such as XXX stand for no real money and have no decimals.
      if (currency.getDefaultFractionDigits() >= 0) {
        return currency;
      }
    } catch (IllegalArgumentException | NullPointerException e) {
      // Refused below, without repeating the value.
    }
    throw new InvalidFieldException("currency");
  }

  @Override
  public String toString() {
    return value.toPlainString() + " " + currency.getCurrencyCode();
  }
}
