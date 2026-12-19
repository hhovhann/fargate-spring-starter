package am.hhovhann.adapters.ohip;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class OhipProtocolTest {

  private final OhipProtocol protocol = new OhipProtocol(new JsonMapper());

  @Test
  void neverAsksForTheFieldThatHoldsGuestData() {
    assertThat(protocol.subscribe("DEMO", null)).contains("primaryKey").doesNotContain("detail");
  }

  @Test
  void sendsThePositionAsText() {
    assertThat(protocol.subscribe("DEMO", "007")).contains("\"offset\":\"007\"");
    assertThat(protocol.subscribe("DEMO", null)).doesNotContain("\"offset\":");
  }

  @Test
  void refusesAnEventOverTheLimit() {
    OhipConnection connection = new OhipConnection(protocol, "", 10, event -> {});

    assertThatThrownBy(() -> connection.onText(null, "x".repeat(11), true))
        .hasMessage("The event is too large");
  }
}
