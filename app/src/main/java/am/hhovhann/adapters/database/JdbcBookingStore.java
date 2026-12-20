package am.hhovhann.adapters.database;

import am.hhovhann.core.Booking;
import am.hhovhann.core.BookingStore;
import am.hhovhann.core.DueBooking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.Source;
import am.hhovhann.core.StreamPosition;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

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

  @Override
  // Read committed, as for payments: the default would lock gaps, and copies could block each
  // other.
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Optional<DueBooking> claimDue(Duration claimFor) {
    Optional<DueBooking> due =
        jdbc.sql(
                """
                select * from booking b where state = 'PENDING' and next_attempt_at <= now(6)
                and not exists (select 1 from booking e where e.hotel = b.hotel
                  and e.reservation = b.reservation and e.id < b.id and e.state = 'PENDING')
                order by next_attempt_at, id limit 1 for update skip locked\
                """)
            .query((row, n) -> new DueBooking(booking(row), row.getInt("attempts") + 1))
            .optional();
    due.ifPresent(claimed -> later(claimed.booking().id(), claimFor, ", attempts = attempts + 1"));
    return due;
  }

  @Override
  public void sent(EventId id) {
    setState(id, "SENT");
  }

  @Override
  public void giveUp(EventId id) {
    setState(id, "FAILED");
  }

  @Override
  public void retryAfter(EventId id, Duration pause) {
    later(id, pause, "");
  }

  private void later(EventId id, Duration pause, String more) {
    jdbc.sql(
            """
            update booking set next_attempt_at = now(6) + interval :ms * 1000 microsecond%s
            where source = :source and event_id = :id\
            """
                .formatted(more))
        .param("ms", pause.toMillis())
        .param("source", id.source().name())
        .param("id", id.value())
        .update();
  }

  private void setState(EventId id, String state) {
    jdbc.sql("update booking set state = :state where source = :source and event_id = :id")
        .param("state", state)
        .param("source", id.source().name())
        .param("id", id.value())
        .update();
  }

  private static Booking booking(ResultSet row) throws SQLException {
    EventId id = new EventId(Source.valueOf(row.getString("source")), row.getString("event_id"));
    return new Booking(
        id, row.getString("event"), row.getString("hotel"), row.getString("reservation"));
  }
}
