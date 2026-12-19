package am.hhovhann.adapters.onprem;

class MessageTooLargeException extends RuntimeException {

  MessageTooLargeException() {
    super("The message is too large");
  }
}
