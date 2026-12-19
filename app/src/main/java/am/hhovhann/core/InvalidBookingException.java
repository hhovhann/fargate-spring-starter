package am.hhovhann.core;

/** Names the field that was refused, never its value: the value may be private or hostile. */
public class InvalidBookingException extends RuntimeException {

  private final String field;

  public InvalidBookingException(String field) {
    super("The field '" + field + "' is missing or not allowed");
    this.field = field;
  }

  public String field() {
    return field;
  }
}
