package am.hhovhann.adapters.database;

import am.hhovhann.core.ListenerLock;
import java.time.Duration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Uses the clock of the database only, because the clocks of two copies can differ. */
@Repository
class JdbcListenerLock implements ListenerLock {

  private final JdbcClient jdbc;

  JdbcListenerLock(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean hold(String chain, String owner, Duration duration) {
    // MySQL works from top to bottom: held_until already sees the new owner.
    jdbc.sql(
            """
            insert into listener_lock (chain, owner, held_until)
            values (:chain, :owner, now(6) + interval :ms * 1000 microsecond) as wanted
            on duplicate key update
              owner = if(listener_lock.held_until < now(6), wanted.owner, listener_lock.owner),
              held_until = if(listener_lock.owner = wanted.owner,
                              wanted.held_until, listener_lock.held_until)\
            """)
        .param("chain", chain)
        .param("owner", owner)
        .param("ms", duration.toMillis())
        .update();
    return jdbc.sql("select count(*) from listener_lock where chain = :chain and owner = :owner")
            .param("chain", chain)
            .param("owner", owner)
            .query(Integer.class)
            .single()
        == 1;
  }

  @Override
  public void release(String chain, String owner) {
    jdbc.sql("delete from listener_lock where chain = :chain and owner = :owner")
        .param("chain", chain)
        .param("owner", owner)
        .update();
  }
}
