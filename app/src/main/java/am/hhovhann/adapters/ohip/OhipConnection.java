package am.hhovhann.adapters.ohip;

import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** One open connection: says hello, subscribes, and hands over each event in order. */
class OhipConnection implements WebSocket.Listener {

  private final OhipProtocol protocol;
  private final String subscription;
  private final int maxCharacters;
  private final Consumer<OhipEvent> onEvent;
  private final StringBuilder incoming = new StringBuilder();
  private final CountDownLatch closed = new CountDownLatch(1);

  OhipConnection(
      OhipProtocol protocol, String subscription, int maxCharacters, Consumer<OhipEvent> onEvent) {
    this.protocol = protocol;
    this.subscription = subscription;
    this.maxCharacters = maxCharacters;
    this.onEvent = onEvent;
  }

  /**
   * @return false when the connection is still open after {@code time}
   */
  boolean awaitClosed(Duration time) throws InterruptedException {
    return closed.await(time.toMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  public void onOpen(WebSocket socket) {
    socket.sendText(protocol.connect(), true);
    socket.request(1);
  }

  @Override
  public CompletionStage<?> onText(WebSocket socket, CharSequence part, boolean last) {
    if (incoming.length() + part.length() > maxCharacters) {
      throw new IllegalStateException("The event is too large");
    }
    incoming.append(part);
    if (last) {
      String message = incoming.toString();
      incoming.setLength(0);
      handle(socket, protocol.read(message));
    }
    socket.request(1);
    return null;
  }

  private void handle(WebSocket socket, OhipProtocol.Message message) {
    switch (message) {
      case OhipProtocol.Message.Connected connected -> socket.sendText(subscription, true);
      case OhipProtocol.Message.Next next -> onEvent.accept(next.event());
      case OhipProtocol.Message.Ended ended -> closed.countDown();
      case OhipProtocol.Message.Ignored ignored -> {}
    }
  }

  @Override
  public CompletionStage<?> onClose(WebSocket socket, int status, String reason) {
    closed.countDown();
    return null;
  }

  @Override
  public void onError(WebSocket socket, Throwable error) {
    closed.countDown();
  }
}
