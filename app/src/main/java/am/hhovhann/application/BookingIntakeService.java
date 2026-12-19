package am.hhovhann.application;

import am.hhovhann.core.Booking;
import am.hhovhann.core.BookingStore;
import am.hhovhann.core.MessageConsole;
import am.hhovhann.core.StreamPosition;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class BookingIntakeService implements BookingIntake {

  private static final Logger log = LoggerFactory.getLogger(BookingIntakeService.class);

  private final BookingStore store;
  private final MessageConsole console;
  private final TransactionTemplate transaction;

  BookingIntakeService(
      BookingStore store, MessageConsole console, TransactionTemplate transaction) {
    this.store = store;
    this.console = console;
    this.transaction = transaction;
  }

  @Override
  public void receive(Booking booking) {
    log.debug("receive(eventId={})", booking.id().value());
    print(booking, store.saveIfNew(booking));
  }

  @Override
  public void receive(Booking booking, StreamPosition position) {
    log.debug("receive(eventId={}, position={})", booking.id().value(), position.position());
    boolean isNew =
        Boolean.TRUE.equals(
            transaction.execute(status -> {
              boolean saved = store.saveIfNew(booking);
              store.savePosition(position);
              return saved;
            }));
    print(booking, isNew);
  }

  @Override
  public void skip(StreamPosition position) {
    log.debug("skip(position={})", position.position());
    store.savePosition(position);
  }

  @Override
  public Optional<String> lastPosition(String chain) {
    log.debug("lastPosition(chain={})", chain);
    return store.positionOf(chain);
  }

  private void print(Booking booking, boolean isNew) {
    if (isNew) {
      console.bookingReceived(booking);
    }
  }
}
