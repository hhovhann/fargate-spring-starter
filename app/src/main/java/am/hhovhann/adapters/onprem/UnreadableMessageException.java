package am.hhovhann.adapters.onprem;

/** The message is not valid XML, or uses XML features we refuse. */
class UnreadableMessageException extends RuntimeException {

  UnreadableMessageException(Throwable cause) {
    super("The message cannot be read", cause);
  }
}
