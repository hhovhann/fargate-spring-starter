package am.hhovhann.core;

import java.util.regex.Pattern;

/**
 * What the payment system tells us about the card. Never its number.
 *
 * @param approvalCode the yes of the bank. The hotel finds the payment again with it
 * @param lastFour the last four digits, or null when we were not told
 */
public record Card(CardType type, String approvalCode, String lastFour) {

  // Too short for a card number, so nobody can pass one off as a code.
  private static final Pattern CODE = Pattern.compile("[A-Za-z0-9]{2,10}");

  // PCI DSS allows to show and to keep these four. Not one more.
  private static final Pattern LAST_FOUR = Pattern.compile("[0-9]{4}");

  public Card {
    if (type == null) {
      throw new InvalidFieldException("card.type");
    }
    if (approvalCode == null || !CODE.matcher(approvalCode).matches()) {
      throw new InvalidFieldException("card.approvalCode");
    }
    if (lastFour != null && !LAST_FOUR.matcher(lastFour).matches()) {
      throw new InvalidFieldException("card.lastFour");
    }
  }

  /** The way people know it from a receipt: VISA **** 1234. */
  public String shown() {
    return lastFour == null ? type.name() : type + " **** " + lastFour;
  }
}
