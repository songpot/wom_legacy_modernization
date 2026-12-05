package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Turns an application call into a SOAP 1.1 envelope.
 *
 * <p>The writer knows nothing about WOM business fields: the caller supplies the
 * operation and its fields, so adding an operation never changes this class.
 * Values are XML-escaped and names are validated, so a value can never inject
 * markup.
 */
@Component
public class SoapEnvelopeWriter {

    private static final Pattern XML_NAME = Pattern.compile("[A-Za-z_][A-Za-z0-9_.-]*");

    public String write(SoapCallRequest request, SoapEnvelopeStyle style) {
        requireName(request.operation(), "operation");
        Map<String, String> prefixes = new LinkedHashMap<>();
        prefixes.put(style.envelopeNamespace(), style.envelopePrefix());
        prefixes.put(style.operationNamespace(), style.operationPrefix());
        int generated = 1;
        for (SoapCallRequest.Field field : request.fields()) {
            requireName(field.name(), "field name");
            if (!prefixes.containsKey(field.namespaceUri())) {
                prefixes.put(field.namespaceUri(), "ns" + generated++);
            }
        }

        StringBuilder xml = new StringBuilder(512);
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        xml.append('<').append(style.envelopePrefix()).append(":Envelope");
        prefixes.forEach((namespace, prefix) -> xml.append(" xmlns:").append(prefix).append("=\"")
                .append(escapeAttribute(namespace)).append('"'));
        xml.append('>');
        xml.append('<').append(style.envelopePrefix()).append(":Header/>");
        xml.append('<').append(style.envelopePrefix()).append(":Body>");
        xml.append('<').append(prefixes.get(style.operationNamespace())).append(':')
                .append(request.operation()).append('>');
        for (SoapCallRequest.Field field : request.fields()) {
            if (field.value() == null) {
                continue;
            }
            String prefix = prefixes.get(field.namespaceUri());
            xml.append('<').append(prefix).append(':').append(field.name()).append('>')
                    .append(escapeText(field.value()))
                    .append("</").append(prefix).append(':').append(field.name()).append('>');
        }
        xml.append("</").append(prefixes.get(style.operationNamespace())).append(':')
                .append(request.operation()).append('>');
        xml.append("</").append(style.envelopePrefix()).append(":Body>");
        xml.append("</").append(style.envelopePrefix()).append(":Envelope>");
        return xml.toString();
    }

    private static void requireName(String value, String what) {
        if (value == null || !XML_NAME.matcher(value).matches()) {
            throw new IllegalArgumentException("invalid XML " + what + ": " + value);
        }
    }

    private static String escapeText(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String escapeAttribute(String value) {
        return escapeText(value).replace("\"", "&quot;").replace("'", "&apos;");
    }
}
