package am.hhovhann.core;

import java.util.regex.Pattern;

final class Identifiers {

  // Plain identifiers only: a line break or escape code could write fake lines to the console.
  private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._:/-]{0,63}");

  private Identifiers() {}

  static void requireAllowed(String field, String value) {
    if (value == null || !ALLOWED.matcher(value).matches()) {
      throw new InvalidFieldException(field);
    }
  }
}
