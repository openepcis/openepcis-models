/*
 * Copyright 2022-2026 benelog GmbH & Co. KG
 *
 *     Licensed under the Apache License, Version 2.0 (the "License");
 *     you may not use this file except in compliance with the License.
 *     You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *     Unless required by applicable law or agreed to in writing, software
 *     distributed under the License is distributed on an "AS IS" BASIS,
 *     WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *     See the License for the specific language governing permissions and
 *     limitations under the License.
 */
package io.openepcis.model.epcis.modifier;

import io.openepcis.constants.EPCIS;
import io.openepcis.model.epcis.util.ConversionNamespaceContext;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import javax.xml.namespace.QName;
import java.util.*;
import static io.openepcis.constants.EPCIS.EPCIS_DEFAULT_NAMESPACES;
import static io.openepcis.constants.EPCIS.PROTECTED_NAMESPACE_OF_CONTEXT;
import static io.openepcis.constants.EPCIS.PROTECTED_NAMESPACE_URIS;

public class CommonExtensionModifier {
    /**
     * Unmarshals XML extension elements into a Map structure.
     *
     * @param value     the list of XML elements to unmarshal
     * @param nsContext the namespace context to use for resolving/storing namespaces
     * @return a map representation of the XML elements
     */
    public static Map<String, Object> unmarshaller(final List<Object> value, final ConversionNamespaceContext nsContext) {
        if (value == null) {
            return Collections.emptyMap();
        }
        return elementReader(value, nsContext);
    }

    // Reads the elements of one level into a map. Each element is read completely (attributes, text
    // and children) before it is added, so that N sibling elements of the same name become a list of N
    // values rather than one merged object, matching the JSON <-> XML reference pairs.
    private static LinkedHashMap<String, Object> elementReader(final List<?> value, final ConversionNamespaceContext nsContext) {
        final LinkedHashMap<String, Object> multiExtensions = new LinkedHashMap<>();
        for (final Object obj : value) {
            if (!(obj instanceof Element)) {
                continue;
            }
            Element valueElement = (Element) obj;
            final String namespaceURI = valueElement.getNamespaceURI();
            // An unqualified child (<id> inside <gs1:masterDataAvailableFor>) stays an unprefixed key,
            // the way the JSON -> XML direction writes an unprefixed key as an unqualified element.
            String nodeName = valueElement.getNodeName();
            // Add namespace mapping for this prefix if not protected
            // Note: We must add ALL prefix->URI mappings, even when multiple prefixes use the same URI
            // (e.g., ns0, ns3, ns4 all mapping to http://example.com/cbvmda/)
            // The populateEventNamespaces method uses putIfAbsent to handle duplicate prefixes safely
            if (!StringUtils.isEmpty(namespaceURI) && !PROTECTED_NAMESPACE_OF_CONTEXT.contains(namespaceURI)) {
                final String prefix = valueElement.getPrefix();
                // An EPCIS namespace without a prefix is no extension namespace, so it gets none
                if (nsContext != null && (!StringUtils.isEmpty(prefix) || !PROTECTED_NAMESPACE_URIS.contains(namespaceURI))) {
                    // JSON needs a prefix: <note xmlns="https://example.com/"> becomes ns1:note
                    nodeName = nsContext.registerExtensionNamespace(namespaceURI, prefix) + ":" + valueElement.getLocalName();
                }
            }
            // If the element contains the default namespace but contains different prefix then replace
            // with right prefix from EPCIS default namespaces
            if (!StringUtils.isEmpty(namespaceURI) && PROTECTED_NAMESPACE_OF_CONTEXT.contains(namespaceURI)) {
                valueElement = replacePrefix(valueElement);
                nodeName = valueElement.getNodeName();
                // Populate the eventNamespaces with respective URI and Prefix
                if (nsContext != null) {
                    nsContext.populateEventNamespaces(namespaceURI, valueElement.getPrefix());
                }
            }
            addSibling(multiExtensions, nodeName, elementContent(valueElement, nsContext));
        }
        return multiExtensions;
    }

    // The JSON value of one element: its text, or a map of its attributes ("@name" / "prefix:name"),
    // its text ("value" next to attributes only, "#text" next to child elements) and its children.
    // An element without any content is the empty string, so <example:flag/> survives the round trip.
    private static Object elementContent(final Element valueElement, final ConversionNamespaceContext nsContext) {
        // Attributes, except namespace declarations and xsi:*: <ex1:test id="some random value">
        final LinkedHashMap<String, Object> attributes = new LinkedHashMap<>();
        final NamedNodeMap attributeNodes = valueElement.getAttributes();
        for (int attr = 0; attributeNodes != null && attr < attributeNodes.getLength(); attr++) {
            final Node attrNode = attributeNodes.item(attr);
            final String attrNodeName = attrNode.getNodeName();
            final String attributeName = attrNodeName.contains(":") ? attrNodeName.split(":")[1] : attrNodeName;
            if (!attributeName.equalsIgnoreCase("xmlns") && !attrNodeName.startsWith("xmlns:") && !attrNodeName.startsWith("xsi:")) {
                final String attributeKey = attrNodeName.contains(":") ? attrNodeName : "@" + attrNodeName;
                attributes.put(attributeKey, attrNode.getNodeValue().trim());
            }
        }

        final List<Node> childElements = new ArrayList<>();
        final StringBuilder text = new StringBuilder();
        final NodeList children = valueElement.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            final Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE) {
                childElements.add(child);
            } else if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) {
                text.append(child.getTextContent());
            }
        }
        final String trimmedText = text.toString().trim();

        if (childElements.isEmpty() && attributes.isEmpty()) {
            // Convert the text using the element's xsi:type (integer/double/boolean); falls back to String
            return trimmedText.isEmpty() ? "" : convertByXsiType(valueElement, trimmedText);
        }

        final LinkedHashMap<String, Object> content = new LinkedHashMap<>(attributes);
        final LinkedHashMap<String, Object> childContent = elementReader(childElements, nsContext);
        if (childElements.isEmpty()) {
            if (!trimmedText.isEmpty()) {
                // Text next to attributes only: <ex:weight unit="KGM">3.5</ex:weight> -> {"@unit", "value"}
                content.put(TEXT_KEY, convertByXsiType(valueElement, trimmedText));
            }
        } else if (!trimmedText.isEmpty()) {
            // Text next to child elements goes under "#text", so a child named "value" cannot
            // overwrite it, nor be written back as the text
            content.put(MIXED_TEXT_KEY, convertByXsiType(valueElement, trimmedText));
        } else if (!attributes.isEmpty() && childContent.size() == 1 && isScalar(childContent.get(TEXT_KEY))) {
            // <ex:a id="1"><value>u</value></ex:a> would be written back as text; an empty "#text"
            // marks "value" as the child element it is
            content.put(MIXED_TEXT_KEY, "");
        }
        content.putAll(childContent);
        return content;
    }

    /** Key of an element's text when it has attributes but no child elements. */
    public static final String TEXT_KEY = "value";

    /** Key of an element's text when it has child elements (mixed content). */
    public static final String MIXED_TEXT_KEY = "#text";

    /**
     * The key of a map that holds the element's text, or null if every non-attribute key is a child
     * element: "#text" when present; otherwise "value", but only when the map has attributes
     * ("@name"), "value" is its only other key and it holds a scalar.
     */
    public static String textKey(final Map<?, ?> content) {
        if (content.containsKey(MIXED_TEXT_KEY)) {
            return MIXED_TEXT_KEY;
        }
        boolean hasAttributes = false;
        for (final Object key : content.keySet()) {
            final String name = String.valueOf(key);
            if (name.startsWith("@")) {
                hasAttributes = true;
            } else if (!TEXT_KEY.equals(name)) {
                return null;
            }
        }
        return hasAttributes && isScalar(content.get(TEXT_KEY)) ? TEXT_KEY : null;
    }

    private static boolean isScalar(final Object value) {
        return value != null && !(value instanceof Map<?, ?>) && !(value instanceof Collection<?>);
    }

    // A second element of the same name at the same level turns the value into a list of all of them.
    @SuppressWarnings("unchecked")
    private static void addSibling(final LinkedHashMap<String, Object> multiExtensions, final String nodeName, final Object content) {
        final Object existingValue = multiExtensions.get(nodeName);
        if (existingValue == null) {
            multiExtensions.put(nodeName, content);
        } else if (existingValue instanceof List<?>) {
            // element content is a scalar or a map, never a list, so a list here holds earlier siblings
            ((List<Object>) existingValue).add(content);
        } else {
            final List<Object> values = new ArrayList<>();
            values.add(existingValue);
            values.add(content);
            multiExtensions.put(nodeName, values);
        }
    }

    // Based on obtained name and value populate the LinkedHashMap to either simple key, value or
    // complex key with value list
    public static void extensionPopulate(final LinkedHashMap<String, Object> multiExtensions, final String nodeName, Object nodeContent, final boolean isXmlAttribute) {
        // Check for null and empty strings to skip adding to the map.
        if (nodeContent instanceof String stringValue && StringUtils.isBlank(stringValue)) {
            return; // Skip adding if nodeContent is null or an empty string.
        }
        // For storing the values with XML attribute and values differentiate the values with keyword
        // value
        if (isXmlAttribute) {
            nodeContent = nodeContent instanceof String ? Map.of("value", nodeContent) : nodeContent;
        }
        // Check if MAP already has an entry with respective key
        if (multiExtensions.containsKey(nodeName)) {
            final Object existingValue = multiExtensions.get(nodeName);
            // Check if the MAP values for key is of ArrayList type
            if (existingValue instanceof List<?>) {
                // If values are of array type then add current value to existing array
                ((List<Object>) existingValue).add(nodeContent);
            } else if (existingValue instanceof Map && nodeContent instanceof Map) {
                final HashMap<String, Object> existingMapValues = (HashMap<String, Object>) existingValue;
                final Map<String, Object> newMapValues = (Map<String, Object>) nodeContent;
                newMapValues.forEach((key, value) -> {
                    if (existingMapValues.containsKey(key)) {
                        final Object existingKeyValue = existingMapValues.get(key);
                        if (existingKeyValue instanceof List) {
                            ((List<Object>) existingKeyValue).add(value);
                        } else {
                            final List<Object> values = new ArrayList<>();
                            values.add(existingKeyValue);
                            values.add(value);
                            existingMapValues.put(key, values);
                        }
                    } else {
                        existingMapValues.put(key, value);
                    }
                });
                multiExtensions.put(nodeName, existingMapValues);
            } else {
                final List<Object> values = new ArrayList<>();
                values.add(existingValue);
                values.add(nodeContent);
                multiExtensions.put(nodeName, values);
            }
        } else {
            // If the entry does not exist for the key in Map then add a new entry
            multiExtensions.put(nodeName, nodeContent);
        }
    }

    // Converting from XML to JSON for default namespace if prefix is different then replace with
    // right prefix from EPCIS Default Namespaces
    public static Element replacePrefix(final Element valueElement) {
        // Find the right default prefix for the corresponding default namespace URI from the Map
        final String correctPrefix = EPCIS_DEFAULT_NAMESPACES.entrySet().stream().filter(entry -> valueElement.getNamespaceURI().equals(entry.getValue())).map(Map.Entry::getKey).findFirst().orElse(null);
        // If the default namespace prefix does not match the one present in tag then replace with right
        // prefix
        if (!StringUtils.isEmpty(correctPrefix) && !correctPrefix.equals(valueElement.getPrefix())) {
            valueElement.setPrefix(correctPrefix);
        }
        return valueElement;
    }

    /**
     * Populates namespaces from JSON-LD context list.
     *
     * @param context   List of context objects (can contain Maps, Strings, or Lists)
     * @param nsContext the namespace context to populate
     */
    public static void populateNamespaces(final List<Object> context, final ConversionNamespaceContext nsContext) {
        if (context == null || context.isEmpty() || nsContext == null) {
            return;
        }
        // Reset event namespaces
        nsContext.resetEventNamespaces();
        for (final Object item : context) {
            processContextItem(item, nsContext);
        }
    }

    private static void processContextItem(Object item, ConversionNamespaceContext nsContext) {
        // Handle Map (JSON object style contexts)
        if (item instanceof Map<?, ?> mapItem) {
            mapItem.forEach((key, value) -> processMapEntry(key, value, nsContext));
            return;
        }
        // Handle String (plain URL contexts)
        if (item instanceof String url) {
            nsContext.populateEventNamespaces(url, null);
            return;
        }
        // Handle List (arrays of strings or maps)
        if (item instanceof List<?> list) {
            list.forEach(element -> {
                if (element instanceof String stringElement) {
                    nsContext.populateEventNamespaces(stringElement, null);
                } else if (element instanceof Map<?, ?> innerMap) {
                    innerMap.forEach((key, value) -> processMapEntry(key, value, nsContext));
                }
            });
        }
    }

    private static void processMapEntry(Object key, Object value, ConversionNamespaceContext nsContext) {
        if (value instanceof String stringValue) {
            nsContext.populateEventNamespaces(stringValue, String.valueOf(key));
        } else if (value instanceof List<?> listValue) {
            listValue.forEach(v -> {
                if (v instanceof String stringV) {
                    nsContext.populateEventNamespaces(stringV, String.valueOf(key));
                }
            });
        }
    }

    /**
     * Finds the required namespace prefix based on provided namespace URI.
     *
     * @param namespace the QName containing the namespace URI to look up
     * @param nsContext the namespace context to search in
     * @return the qualified name with prefix (e.g., "prefix:localPart")
     */
    public static String getNamespacePrefix(final QName namespace, final ConversionNamespaceContext nsContext) {
        // Get all namespaces from context
        final Map<String, String> allNamespaces = nsContext != null ? nsContext.getAllNamespaces() : Collections.emptyMap();
        // Try to find a prefix directly mapped to the namespace URI
        String prefix = allNamespaces.get(namespace.getNamespaceURI());

        // A standard namespace (gs1, cbv, ...) is kept out of the context, so take its prefix from the EPCIS defaults
        if (StringUtils.isBlank(prefix)) {
            prefix = EPCIS.EPCIS_DEFAULT_NAMESPACES.entrySet().stream()
                    .filter(entry -> namespace.getNamespaceURI().equals(entry.getValue()))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);
        }

        // If the prefix is not found then get the prefix from the namespaceURI by extracting the trailing values
        if (StringUtils.isBlank(prefix)) {
            // Remove trailing '/' if present for uniform handling and build the prefix
            final String namespaceURI = namespace.getNamespaceURI();
            final String processedURI = StringUtils.removeEnd(namespaceURI, "/");
            final int lastSlashIndex = processedURI.lastIndexOf('/');
            prefix = lastSlashIndex != -1 ? processedURI.substring(lastSlashIndex + 1) : "";
            return prefix + ":" + namespace.getLocalPart();
        }
        return prefix + ":" + namespace.getLocalPart();
    }

    // Reads the element's xsi:type (e.g. xsd:integer) and converts the text to the matching Java type.
    private static Object convertByXsiType(final Element element, final String textValue) {
        // Try the namespace-aware lookup first, then fall back to the literal "xsi:type" attribute name
        String xsiType = element.getAttributeNS(EPCIS.XML_SCHEMA_INSTANCE, "type");
        if (StringUtils.isBlank(xsiType)) {
            xsiType = element.getAttribute("xsi:type"); // fallback for non-namespace-aware DOMs
        }
        if (StringUtils.isBlank(xsiType)) {
            return textValue; // No xsi:type, return as String
        }
        // Strip any prefix so "xsd:integer" and "integer" are treated the same
        final String type = xsiType.contains(":") ? xsiType.substring(xsiType.indexOf(":") + 1) : xsiType;
        try {
            switch (type) {
                // Integer family, prefer Integer and widen to Long only if it overflows
                case "integer", "int", "long", "short", "byte", "nonNegativeInteger", "positiveInteger", "nonPositiveInteger", "negativeInteger", "unsignedInt", "unsignedLong", "unsignedShort", "unsignedByte" -> {
                    try {
                        return Integer.valueOf(textValue); // "10" -> 10
                    } catch (final NumberFormatException overflow) {
                        return Long.valueOf(textValue); // large value -> Long
                    }
                }
                // Floating point / decimal family
                case "double", "float", "decimal" -> {
                    return Double.valueOf(textValue); // "10.5" -> 10.5
                }
                // Boolean, accept the XSD-legal 1/0 as well as true/false
                case "boolean" -> {
                    if ("true".equalsIgnoreCase(textValue) || "1".equals(textValue)) {
                        return Boolean.TRUE;
                    }
                    if ("false".equalsIgnoreCase(textValue) || "0".equals(textValue)) {
                        return Boolean.FALSE;
                    }
                    return textValue;
                }
                // dateTime/date/time/string/anyURI and every unknown type stay as String,
                default -> {
                    return textValue;
                }
            }
        } catch (final NumberFormatException e) {
            // If conversion fails, return as String
            return textValue;
        }
    }

    private CommonExtensionModifier() {
    }
}
