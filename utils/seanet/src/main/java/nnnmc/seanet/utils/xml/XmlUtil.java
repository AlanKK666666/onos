package nnnmc.seanet.utils.xml;

import com.google.common.io.Resources;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;

/**
 *
 * parse netconf content by dom
 *
 * @author luliangwei
 */
public final class XmlUtil {
	/**
	 * logger
	 */
	private static final Logger LOGGER = LoggerFactory.getLogger(XmlUtil.class);
	private static final DocumentBuilderFactory FACTORY = DocumentBuilderFactory.newInstance();
	private static final Templates PRETTY_PRINT_TEMPLATE;

	static {
		try {
			FACTORY.setNamespaceAware(true);
			FACTORY.setCoalescing(true);
			FACTORY.setIgnoringElementContentWhitespace(true);
			FACTORY.setIgnoringComments(true);
		} catch (Exception e) {
			LOGGER.error("initial document builder failed in XmlUtil.java", e);
			throw new ExceptionInInitializerError(e);
		}
	}

	static {
		try {
			PRETTY_PRINT_TEMPLATE = TransformerFactory.newInstance()
					.newTemplates(new StreamSource(Resources.getResource(
							XmlUtil.class, "/pretty-print.xsl").openStream()));
		} catch (IOException | TransformerConfigurationException e ) {
			LOGGER.error("error initial xml print transformer in XmlUtil", e);
			throw new ExceptionInInitializerError(e);
		}
	}

	private static final ThreadLocal<DocumentBuilder> DEFAULT_DOM_BUILDER = new ThreadLocal<>() {
		@Override
		protected DocumentBuilder initialValue() {
			try {
				return FACTORY.newDocumentBuilder();
			} catch (final ParserConfigurationException e) {
				throw new IllegalStateException("Failed to create threadLocal dom builder", e);
			}
		}

		@Override
		public void set(final DocumentBuilder value) {
			throw new UnsupportedOperationException();
		}
	};

	private static Transformer newIndentingTransformer() throws TransformerConfigurationException {
		final Transformer ret = PRETTY_PRINT_TEMPLATE.newTransformer();
		ret.setOutputProperty(OutputKeys.INDENT, "yes");
		return ret;
	}

	/**
	 * parse xml from inputStream
	 *
	 * @param in	xml input
	 * @return	Document
	 * @throws IOException	io exception
	 * @throws SAXException sax exception
	 */
	public static Document readToDocument(final InputStream in) throws IOException, SAXException {
		Document doc = DEFAULT_DOM_BUILDER.get().parse(in);
		doc.getDocumentElement().normalize();
		return doc;
	}

	public static Document newDocument() {
		return DEFAULT_DOM_BUILDER.get().newDocument();
	}


	public static Document readToDocument(final String xmlContent) throws IOException, SAXException {
		return readToDocument(new ByteArrayInputStream(xmlContent.getBytes(StandardCharsets.UTF_8)));
	}

	public static Element readXmlToElement(final String xmlContent) throws IOException, SAXException {
		return readToDocument(xmlContent).getDocumentElement();
	}

	public static String readElementToXml(final Element xml) {
		return readElementToXml(xml, false);
	}

	public static String readDocumentToXml(final Document doc) {
		return readElementToXml(doc.getDocumentElement());
	}


	public static String readElementToXml(final Element xml, final boolean addXmlDeclaration) {
		final StringWriter writer = new StringWriter();
		try {
			Transformer transformer = newIndentingTransformer();
			transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, addXmlDeclaration ? "no" : "yes");
			transformer.transform(new DOMSource(xml), new StreamResult(writer));
		} catch (TransformerException e) {
			throw new IllegalStateException("Unable to serialize xml element " + xml, e);
		}
		return writer.toString().trim();
	}

}
