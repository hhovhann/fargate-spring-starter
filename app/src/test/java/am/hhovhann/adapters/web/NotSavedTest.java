package am.hhovhann.adapters.web;

import static am.hhovhann.PaymentCalls.payment;
import static am.hhovhann.PaymentCalls.send;
import static org.assertj.core.api.Assertions.assertThat;

import am.hhovhann.IntegrationTest;
import am.hhovhann.core.BookingStore;
import am.hhovhann.core.PaymentStore;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;

/** The database is away: we must never say "OK". */
@ExtendWith(OutputCaptureExtension.class)
class NotSavedTest extends IntegrationTest {

  private static final String PRIVATE = "text from the database error";

  @TestBean private BookingStore bookings;
  @TestBean private PaymentStore payments;

  static BookingStore bookings() {
    return broken(BookingStore.class);
  }

  static PaymentStore payments() {
    return broken(PaymentStore.class);
  }

  private static <T> T broken(Class<T> type) {
    return type.cast(
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, arguments) -> {
              if (method.getDeclaringClass() == Object.class) {
                return method.invoke(type, arguments);
              }
              throw new DataAccessResourceFailureException(PRIVATE);
            }));
  }

  @Test
  void asksOperaToSendTheBookingAgain(CapturedOutput output) {
    String xml =
        "<Envelope><ReservationEvent><EventId>e</EventId><Type>T</Type><HotelCode>H</HotelCode>"
            + "<Reference>R</Reference></ReservationEvent></Envelope>";

    int status =
        http(OPERA)
            .post()
            .uri("/opera/onprem/bookings")
            .contentType(MediaType.TEXT_XML)
            .body(xml)
            .exchange((request, response) -> response.getStatusCode().value());

    assertThat(status).isEqualTo(503);
    assertThat(output).contains("message not saved").doesNotContain(PRIVATE, "IN   OXI");
  }

  @Test
  void asksThePaymentSystemToSendThePaymentAgain(CapturedOutput output) {
    var answer = send(http(PAYMENTS), payment("T-1", "DEMO1", ""));

    assertThat(answer.status()).isEqualTo(503);
    assertThat(answer.body()).doesNotContain(PRIVATE);
    assertThat(output).doesNotContain(PRIVATE, "IN   PAY");
  }
}
