package am.hhovhann.adapters.onprem;

import am.hhovhann.adapters.SafeXml;
import am.hhovhann.core.Booking;
import am.hhovhann.core.EventId;
import am.hhovhann.core.InvalidFieldException;
import am.hhovhann.core.Source;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/** Takes the facts we need out of the XML. Everything else in the message is ignored. */
@Component
class OxiBookingReader {

  private static final String ANY_NAMESPACE = "*";

  Booking read(byte[] xml) {
    Element event = single(root(xml), "ReservationEvent");
    return new Booking(
        new EventId(Source.OXI, text(event, "EventId")),
        text(event, "Type"),
        text(event, "HotelCode"),
        text(event, "Reference"));
  }

  private static Element root(byte[] xml) {
    try {
      return SafeXml.read(xml).getDocumentElement();
    } catch (SAXException e) {
      throw new UnreadableMessageException(e);
    }
  }

  private static String text(Element parent, String name) {
    return single(parent, name).getTextContent();
  }

  private static Element single(Element parent, String name) {
    NodeList found = parent.getElementsByTagNameNS(ANY_NAMESPACE, name);
    if (found.getLength() != 1) {
      throw new InvalidFieldException(name);
    }
    return (Element) found.item(0);
  }
}
