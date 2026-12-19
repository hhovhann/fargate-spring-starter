package am.hhovhann.core;

import java.time.Duration;

/** Lets one copy of the app at a time listen to a hotel chain. */
public interface ListenerLock {

  /**
   * Takes the lock when it is free or has run out, and extends it when we hold it.
   *
   * @return whether {@code owner} holds the lock now
   */
  boolean hold(String chain, String owner, Duration duration);

  void release(String chain, String owner);
}
