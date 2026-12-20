package am.hhovhann.adapters.database;

import am.hhovhann.core.MessageHistory;
import am.hhovhann.core.SavedMessage;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcMessageHistory implements MessageHistory {

  private final JdbcClient jdbc;

  JdbcMessageHistory(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<SavedMessage> latest(int limit) {
    return jdbc.sql(
            """
            select received_at, 'BOOKING' type, event_id id, hotel, reservation,
              concat(event, ' ', state) state
            from booking
            union all
            select received_at, 'PAYMENT', transaction_id, hotel, reservation, state
            from payment
            order by received_at desc limit :limit\
            """)
        .param("limit", limit)
        .query(SavedMessage.class)
        .list();
  }
}
