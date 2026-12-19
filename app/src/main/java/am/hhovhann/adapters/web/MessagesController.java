package am.hhovhann.adapters.web;

import am.hhovhann.core.MessageHistory;
import am.hhovhann.core.SavedMessage;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shows what was saved, newest first. */
@RestController
class MessagesController {

  private static final int SHOWN = 50;

  private final MessageHistory history;

  MessagesController(MessageHistory history) {
    this.history = history;
  }

  @GetMapping("/api/messages")
  List<SavedMessage> latest() {
    return history.latest(SHOWN);
  }
}
