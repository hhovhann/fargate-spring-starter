package am.hhovhann.adapters.database;

import am.hhovhann.core.Booking;
import am.hhovhann.core.BookingStore;
import am.hhovhann.core.StreamPosition;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcBookingStore implements BookingStore {

  private final JdbcClient jdbc;

  JdbcBookingStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean saveIfNew(Booking booking) {
    try {
      jdbc.sql(
              """
              insert into booking (source, event_id, event, hotel, reservation)
              values (:source, :eventId, :event, :hotel, :reservation)\
              """)
          .param("source", booking.id().source().name())
          .param("eventId", booking.id().value())
          .param("event", booking.event())
          .param("hotel", booking.hotel())
          .param("reservation", booking.reservation())
          .update();
      return true;
    } catch (DuplicateKeyException e) {
      // Not "insert ignore": that would hide every other reason why a booking was not saved.
      return false;
    }
  }

  @Override
  public void savePosition(StreamPosition position) {
    jdbc.sql(
            """
            insert into stream_position (chain, position) values (:chain, :position) as latest
            on duplicate key update position = latest.position\
            """)
        .param("chain", position.chain())
        .param("position", position.position())
        .update();
  }

  @Override
  public Optional<String> positionOf(String chain) {
    return jdbc.sql("select position from stream_position where chain = :chain")
        .param("chain", chain)
        .query(String.class)
        .optional();
  }
}
