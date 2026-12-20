package am.hhovhann.core;

import java.util.regex.Pattern;

/**
 * What the payment app tells us about the card. Never its number.
 *
 * @param approvalCode the yes of the bank. The hotel finds the payment again with it
 */
public record Card(CardType type, String approvalCode) {

  // Too short for a card number, so nobody can pass one off as a code.
  private static final Pattern CODE = Pattern.compile("[A-Za-z0-9]{2,10}");

  public Card {
    if (type == null) {
      throw new InvalidFieldException("card.type");
    }
    if (approvalCode == null || !CODE.matcher(approvalCode).matches()) {
      throw new InvalidFieldException("card.approvalCode");
    }
  }
}
