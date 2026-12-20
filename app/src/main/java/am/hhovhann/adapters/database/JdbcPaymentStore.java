package am.hhovhann.adapters.database;

import am.hhovhann.core.Amount;
import am.hhovhann.core.Card;
import am.hhovhann.core.CardType;
import am.hhovhann.core.DuePayment;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PaymentStore;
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
class JdbcPaymentStore implements PaymentStore {

  private final JdbcClient jdbc;

  JdbcPaymentStore(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Saved save(Payment payment) {
    try {
      jdbc.sql(
              """
              insert into payment (transaction_id, hotel, reservation, amount, currency,
                card_type, approval_code, card_last_four)
              values (:id, :hotel, :reservation, :amount, :currency,
                :cardType, :approvalCode, :lastFour)\
              """)
          .param("id", payment.transactionId())
          .param("hotel", payment.hotel())
          .param("reservation", payment.reservation())
          .param("amount", payment.amount().value())
          .param("currency", payment.amount().currency().getCurrencyCode())
          .param("cardType", payment.card() == null ? null : payment.card().type().name())
          .param("approvalCode", payment.card() == null ? null : payment.card().approvalCode())
          .param("lastFour", payment.card() == null ? null : payment.card().lastFour())
          .update();
      return Saved.NEW;
    } catch (DuplicateKeyException e) {
      Payment known =
          jdbc.sql("select * from payment where transaction_id = :id")
              .param("id", payment.transactionId())
              .query((row, n) -> payment(row))
              .single();
      return known.equals(payment) ? Saved.SAME : Saved.DIFFERENT;
    }
  }

  @Override
  // Read committed: the default would also lock the gaps between payments, and two copies could
  // then block each other.
  @Transactional(isolation = Isolation.READ_COMMITTED)
  public Optional<DuePayment> claimDue(Duration claimFor) {
    // "skip locked": a payment that another copy is taking right now is not for us.
    Optional<DuePayment> due =
        jdbc.sql(
                """
                select * from payment where state = 'PENDING' and next_attempt_at <= now(6)
                order by next_attempt_at limit 1 for update skip locked\
                """)
            .query((row, n) -> new DuePayment(payment(row), row.getInt("attempts") + 1))
            .optional();
    due.ifPresent(claimed -> {
      String id = claimed.payment().transactionId();
      jdbc.sql("update payment set attempts = attempts + 1 where transaction_id = :id")
          .param("id", id)
          .update();
      retryAfter(id, claimFor);
    });
    return due;
  }

  @Override
  public void posted(String transactionId) {
    setState(transactionId, "POSTED");
  }

  @Override
  public void giveUp(String transactionId) {
    setState(transactionId, "FAILED");
  }

  @Override
  public void retryAfter(String transactionId, Duration pause) {
    jdbc.sql(
            """
            update payment set next_attempt_at = now(6) + interval :ms * 1000 microsecond
            where transaction_id = :id\
            """)
        .param("ms", pause.toMillis())
        .param("id", transactionId)
        .update();
  }

  private void setState(String transactionId, String state) {
    jdbc.sql("update payment set state = :state where transaction_id = :id")
        .param("state", state)
        .param("id", transactionId)
        .update();
  }

  private static Payment payment(ResultSet row) throws SQLException {
    // The column has four decimals for every currency. The amount restores the right number.
    Amount amount =
        Amount.of(row.getBigDecimal("amount").stripTrailingZeros(), row.getString("currency"));
    String type = row.getString("card_type");
    Card card =
        type == null
            ? null
            : new Card(
                CardType.valueOf(type),
                row.getString("approval_code"),
                row.getString("card_last_four"));
    return new Payment(
        row.getString("transaction_id"),
        row.getString("hotel"),
        row.getString("reservation"),
        amount,
        card);
  }
}
