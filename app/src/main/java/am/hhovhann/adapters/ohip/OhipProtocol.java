package am.hhovhann.adapters.ohip;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The messages of the OHIP Streaming API: GraphQL subscriptions over a WebSocket. */
@Component
class OhipProtocol {

  static final String SUBPROTOCOL = "graphql-transport-ws";

  private static final String SUBSCRIPTION_ID = "bookings";

  // We ask for these fields only. The "detail" field holds guest data, so we never request it.
  private static final String QUERY =
      "subscription Bookings($input: NewEventInput!) { newEvent(input: $input) {"
          + " metadata { offset uniqueEventId } eventName hotelId primaryKey } }";

  private final JsonMapper json;

  OhipProtocol(JsonMapper json) {
    this.json = json;
  }

  String connect() {
    return json.writeValueAsString(Map.of("type", "connection_init"));
  }

  /** Continues after {@code lastOffset}. Without one, only new events are sent. */
  String subscribe(String chain, String lastOffset) {
    Map<String, Object> input = new HashMap<>();
    input.put("chainCode", chain);
    if (lastOffset != null) {
      input.put("offset", lastOffset);
    }
    return json.writeValueAsString(
        Map.of(
            "id",
            SUBSCRIPTION_ID,
            "type",
            "subscribe",
            "payload",
            Map.of("query", QUERY, "variables", Map.of("input", input))));
  }

  Message read(String text) {
    JsonNode message = json.readTree(text);
    return switch (message.path("type").asString("")) {
      case "connection_ack" -> new Message.Connected();
      case "next" -> new Message.Next(event(message.at("/payload/data/newEvent")));
      case "error", "complete" -> new Message.Ended();
      default -> new Message.Ignored();
    };
  }

  private static OhipEvent event(JsonNode event) {
    return new OhipEvent(
        event.at("/metadata/offset").asString(""),
        event.at("/metadata/uniqueEventId").asString(""),
        event.path("eventName").asString(""),
        event.path("hotelId").asString(""),
        event.path("primaryKey").asString(""));
  }

  sealed interface Message {
    record Connected() implements Message {}

    record Next(OhipEvent event) implements Message {}

    record Ended() implements Message {}

    record Ignored() implements Message {}
  }
}
