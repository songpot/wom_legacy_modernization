package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallResult;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Parses a SOAP 1.1/1.2 response without trusting HTTP status codes.
 *
 * <p>The parser never assumes "HTTP 200 means the business call succeeded": it
 * requires an explicit result code element ({@code ReturnCode}/{@code ResultCode})
 * with value 0. Anything else is surfaced as a SOAP fault, a business error or an
 * unverified structure.
 */
@Component
public class SoapResponseParser {

    private static final List<String> RESULT_CODE_ELEMENTS = List.of("ReturnCode", "ResultCode", "RetCode");

    private final DocumentBuilderFactory factory;

    public SoapResponseParser() {
        factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        try {
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        } catch (ParserConfigurationException | IllegalArgumentException unsupported) {
            throw new IllegalStateException("secure XML parser is not available", unsupported);
        }
    }

    public ParsedSoapResponse parse(String xml) {
        if (xml == null || xml.isBlank()) {
            return ParsedSoapResponse.malformed();
        }
        Document document;
        try {
            DocumentBuilder builder = factory.newDocumentBuilder();
            document = builder.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception malformed) {
            return ParsedSoapResponse.malformed();
        }

        Element envelope = document.getDocumentElement();
        if (envelope == null || !"Envelope".equals(localName(envelope))) {
            return new ParsedSoapResponse(ParsedSoapResponse.Kind.UNEXPECTED_STRUCTURE, localName(envelope),
                    null, null, "the root element is not a SOAP Envelope");
        }
        Optional<Element> body = childByLocalName(envelope, "Body");
        if (body.isEmpty()) {
            return new ParsedSoapResponse(ParsedSoapResponse.Kind.UNEXPECTED_STRUCTURE, null, null, null,
                    "the SOAP Envelope has no Body");
        }
        List<Element> bodyChildren = children(body.get());
        if (bodyChildren.isEmpty()) {
            return new ParsedSoapResponse(ParsedSoapResponse.Kind.UNEXPECTED_STRUCTURE, null, null, null,
                    "the SOAP Body is empty");
        }

        Element payload = bodyChildren.get(0);
        if ("Fault".equals(localName(payload))) {
            return parseFault(payload);
        }

        Optional<String> code = findDescendant(payload, RESULT_CODE_ELEMENTS);
        if (code.isEmpty()) {
            return new ParsedSoapResponse(ParsedSoapResponse.Kind.UNEXPECTED_STRUCTURE, localName(payload), null,
                    null, "no verified result code element in the response");
        }
        String trimmed = code.get().trim();
        if ("0".equals(trimmed)) {
            return new ParsedSoapResponse(ParsedSoapResponse.Kind.SUCCESS, localName(payload), trimmed, null, null);
        }
        return new ParsedSoapResponse(ParsedSoapResponse.Kind.BUSINESS_ERROR, localName(payload), trimmed, null,
                null);
    }

    /** Maps a parsed response onto the transport-neutral application result. */
    public SoapCallResult toResult(String xml, int httpStatus) {
        ParsedSoapResponse parsed = parse(xml);
        return switch (parsed.kind()) {
            case SUCCESS -> SoapCallResult.success(httpStatus, parsed.businessCode());
            case BUSINESS_ERROR -> SoapCallResult.businessError(httpStatus, parsed.businessCode(),
                    "the response reported a non-zero result code");
            case SOAP_FAULT -> SoapCallResult.soapFault(httpStatus, parsed.faultCode(), parsed.faultMessage());
            case MALFORMED -> SoapCallResult.of(SoapCallResult.Outcome.MALFORMED_RESPONSE,
                    "MALFORMED_SOAP_RESPONSE");
            case UNEXPECTED_STRUCTURE -> "no verified result code element in the response"
                    .equals(parsed.faultMessage())
                    ? SoapCallResult.contractNotVerified(parsed.faultMessage())
                    : new SoapCallResult(SoapCallResult.Outcome.UNEXPECTED_STRUCTURE,
                            httpStatus, null, null, parsed.faultMessage());
        };
    }

    private static ParsedSoapResponse parseFault(Element fault) {
        String code = findDescendant(fault, List.of("faultcode"))
                .or(() -> findDescendant(fault, List.of("Value")))
                .orElse(null);
        String message = findDescendant(fault, List.of("faultstring"))
                .or(() -> findDescendant(fault, List.of("Text")))
                .orElse(null);
        return new ParsedSoapResponse(ParsedSoapResponse.Kind.SOAP_FAULT, "Fault", null, code, message);
    }

    private static String localName(Element element) {
        if (element == null) {
            return null;
        }
        return element.getLocalName() == null ? element.getNodeName() : element.getLocalName();
    }

    private static List<Element> children(Element parent) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int index = 0; index < nodes.getLength(); index += 1) {
            Node node = nodes.item(index);
            if (node.getNodeType() == Node.ELEMENT_NODE) {
                result.add((Element) node);
            }
        }
        return result;
    }

    private static Optional<Element> childByLocalName(Element parent, String name) {
        return children(parent).stream().filter(element -> name.equals(localName(element))).findFirst();
    }

    private static Optional<String> findDescendant(Element parent, List<String> names) {
        for (Element child : children(parent)) {
            if (names.contains(localName(child))) {
                return Optional.ofNullable(child.getTextContent());
            }
            Optional<String> nested = findDescendant(child, names);
            if (nested.isPresent()) {
                return nested;
            }
        }
        return Optional.empty();
    }
}
