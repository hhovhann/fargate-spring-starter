package am.hhovhann.adapters.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import am.hhovhann.IntegrationTest;
import am.hhovhann.Together;
import am.hhovhann.core.ListenerLock;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class JdbcListenerLockTest extends IntegrationTest {

  private static final Duration LONG = Duration.ofMinutes(1);
  private static final Duration SHORT = Duration.ofMillis(300);

  @Autowired private ListenerLock lock;

  private final String chain = UUID.randomUUID().toString();

  @Test
  void onlyTheHolderKeepsIt() {
    assertThat(lock.hold(chain, "first", LONG)).isTrue();
    assertThat(lock.hold(chain, "second", LONG)).isFalse();
    assertThat(lock.hold(chain, "first", LONG)).isTrue();
  }

  @Test
  void anotherCopyTakesOverWhenTheHolderIsSilent() {
    lock.hold(chain, "dead", SHORT);

    await().until(() -> lock.hold(chain, "second", LONG));
    assertThat(lock.hold(chain, "dead", LONG)).isFalse();
  }

  @Test
  void aSignOfLifeExtendsIt() {
    lock.hold(chain, "first", SHORT);
    lock.hold(chain, "first", LONG);

    await().during(SHORT.multipliedBy(2)).until(() -> !lock.hold(chain, "second", LONG));
  }

  @Test
  void isFreeAtOnceAfterARelease() {
    lock.hold(chain, "first", LONG);
    lock.release(chain, "second"); // Not the holder, so this changes nothing.
    assertThat(lock.hold(chain, "second", LONG)).isFalse();

    lock.release(chain, "first");
    assertThat(lock.hold(chain, "second", LONG)).isTrue();
  }

  @Test
  void oneOfManyGetsIt() throws Exception {
    assertThat(Together.run(8, () -> lock.hold(chain, Thread.currentThread().getName(), LONG)))
        .containsOnlyOnce(true);
  }
}
