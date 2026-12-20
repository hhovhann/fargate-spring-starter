package am.hhovhann.adapters.paymentsout;

import am.hhovhann.adapters.SafeXml;
import am.hhovhann.core.Card;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import java.time.LocalDate;
import org.springframework.web.util.HtmlUtils;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/** The MakePayment messages of Opera 5.6, following Oracle's public OWS specification. */
final class OwsMessages {

  static final String ACTION =
      "http://webservices.micros.com/ows/5.1/ResvAdvanced.wsdl#MakePayment";

  private static final String MAKE_PAYMENT =
      """
      <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body>
      <MakePaymentRequest xmlns="http://webservices.micros.com/og/4.3/ResvAdvanced/"
          xmlns:c="http://webservices.micros.com/og/4.3/Common/">
        <Posting PostDate="%s" ShortInfo="%s" Charge="%s"><ReservationRequestBase>
          <HotelReference hotelCode="%s"/>
          <ReservationID><c:UniqueID type="EXTERNAL">%s</c:UniqueID></ReservationID>
        </ReservationRequestBase></Posting>
        <Reference>%s</Reference>
      </MakePaymentRequest></soap:Body></soap:Envelope>\
      """;

  // Our own assumption for a reference Opera already has. Oracle does not document it.
  private static final String DUPLICATE = "DUPLICATE_REFERENCE";

  private OwsMessages() {}

  static String makePayment(Payment payment, LocalDate today) {
    // The core allows no XML characters in these values. Escaped anyway, in case that changes.
    Card card = payment.card();
    return MAKE_PAYMENT.formatted(
        today,
        card == null ? "" : card.type() + " " + card.approvalCode(),
        payment.amount().value().toPlainString(),
        HtmlUtils.htmlEscape(payment.hotel()),
        HtmlUtils.htmlEscape(payment.reservation()),
        HtmlUtils.htmlEscape(payment.transactionId()));
  }

  /** Anything but a clear answer counts as a failure, so the payment is sent again. */
  static PostingResult result(byte[] answer) {
    try {
      NodeList results =
          SafeXml.read(answer == null ? new byte[0] : answer).getElementsByTagNameNS("*", "Result");
      if (results.getLength() != 1) {
        return PostingResult.FAILED;
      }
      Element result = (Element) results.item(0);
      if ("SUCCESS".equals(result.getAttribute("resultStatusFlag"))) {
        return PostingResult.POSTED;
      }
      return DUPLICATE.equals(result.getTextContent().strip())
          ? PostingResult.ALREADY_POSTED
          : PostingResult.FAILED;
    } catch (SAXException e) {
      return PostingResult.FAILED;
    }
  }
}
