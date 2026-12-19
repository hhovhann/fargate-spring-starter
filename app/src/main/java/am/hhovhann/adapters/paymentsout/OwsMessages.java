package am.hhovhann.adapters.paymentsout;

import am.hhovhann.adapters.SafeXml;
import am.hhovhann.core.Payment;
import am.hhovhann.core.PostingResult;
import java.io.StringWriter;
import java.time.LocalDate;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/** The MakePayment messages of Opera 5.6, following Oracle's public OWS specification. */
final class OwsMessages {

  static final String ACTION =
      "http://webservices.micros.com/ows/5.1/ResvAdvanced.wsdl#MakePayment";

  private static final String SOAP = "http://schemas.xmlsoap.org/soap/envelope/";
  private static final String PAYMENTS = "http://webservices.micros.com/og/4.3/ResvAdvanced/";
  private static final String COMMON = "http://webservices.micros.com/og/4.3/Common/";

  // Our own assumption for a reference Opera already has. Oracle does not document it.
  private static final String DUPLICATE = "DUPLICATE_REFERENCE";

  private OwsMessages() {}

  static String makePayment(Payment payment, LocalDate today) {
    StringWriter text = new StringWriter();
    try {
      XMLStreamWriter xml = XMLOutputFactory.newDefaultFactory().createXMLStreamWriter(text);
      xml.writeStartElement("soap", "Envelope", SOAP);
      xml.writeNamespace("soap", SOAP);
      xml.writeStartElement("soap", "Body", SOAP);
      xml.writeStartElement("", "MakePaymentRequest", PAYMENTS);
      xml.writeDefaultNamespace(PAYMENTS);
      xml.writeNamespace("c", COMMON);
      writePosting(xml, payment, today);
      xml.writeStartElement(PAYMENTS, "Reference");
      xml.writeCharacters(payment.transactionId());
      xml.writeEndDocument();
      xml.close();
    } catch (XMLStreamException e) {
      throw new IllegalStateException("The payment message cannot be written", e);
    }
    return text.toString();
  }

  private static void writePosting(XMLStreamWriter xml, Payment payment, LocalDate today)
      throws XMLStreamException {
    xml.writeStartElement(PAYMENTS, "Posting");
    xml.writeAttribute("PostDate", today.toString());
    xml.writeAttribute("Charge", payment.amount().value().toPlainString());
    xml.writeStartElement(PAYMENTS, "ReservationRequestBase");
    xml.writeEmptyElement(PAYMENTS, "HotelReference");
    xml.writeAttribute("hotelCode", payment.hotel());
    xml.writeStartElement(PAYMENTS, "ReservationID");
    xml.writeStartElement(COMMON, "UniqueID");
    xml.writeAttribute("type", "EXTERNAL");
    xml.writeCharacters(payment.reservation());
    xml.writeEndElement();
    xml.writeEndElement();
    xml.writeEndElement();
    xml.writeEndElement();
  }

  static PostingResult result(byte[] answer) {
    try {
      Document document = SafeXml.read(answer);
      NodeList results = document.getElementsByTagNameNS("*", "Result");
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
