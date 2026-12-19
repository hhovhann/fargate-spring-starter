package am.hhovhann.adapters.onprem;

import am.hhovhann.core.Booking;
import am.hhovhann.core.InvalidBookingException;
import am.hhovhann.core.Source;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Takes the four facts we need out of the XML. Everything else in the message is ignored. */
@Component
class OxiBookingReader {

  private static final String ANY_NAMESPACE = "*";
  private static final String DISALLOW_DOCTYPE =
      "http://apache.org/xml/features/disallow-doctype-decl";

  Booking read(byte[] xml) {
    Document document = parse(xml);
    Element event = single(document.getDocumentElement(), "ReservationEvent");
    return new Booking(
        Source.OXI, text(event, "Type"), text(event, "HotelCode"), text(event, "Reference"));
  }

  private static Document parse(byte[] xml) {
    try {
      DocumentBuilder builder = secureFactory().newDocumentBuilder();
      // The default handler of the JDK prints parts of a broken message to the console.
      builder.setErrorHandler(new DefaultHandler());
      return builder.parse(new ByteArrayInputStream(xml));
    } catch (SAXException | IOException e) {
      throw new UnreadableMessageException(e);
    } catch (ParserConfigurationException e) {
      throw new IllegalStateException("The XML parser cannot be made safe", e);
    }
  }

  // No document type means no external entities: a message cannot read files or call other servers.
  private static DocumentBuilderFactory secureFactory() throws ParserConfigurationException {
    DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
    factory.setFeature(DISALLOW_DOCTYPE, true);
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setXIncludeAware(false);
    factory.setExpandEntityReferences(false);
    factory.setNamespaceAware(true);
    return factory;
  }

  private static String text(Element parent, String name) {
    return single(parent, name).getTextContent();
  }

  private static Element single(Element parent, String name) {
    NodeList found = parent.getElementsByTagNameNS(ANY_NAMESPACE, name);
    if (found.getLength() != 1) {
      throw new InvalidBookingException(name);
    }
    return (Element) found.item(0);
  }
}
