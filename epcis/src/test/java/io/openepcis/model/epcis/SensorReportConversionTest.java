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
package io.openepcis.model.epcis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.openepcis.model.epcis.modifier.PlainDecimalAdapter;
import io.openepcis.model.epcis.util.ConversionNamespaceContext;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.Marshaller;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.transform.stream.StreamSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SensorReportConversionTest {

  @ParameterizedTest(name = "JSON {0} -> XML {1}")
  @CsvSource({
    "Temperature, gs1:Temperature",
    "gs1:Temperature, gs1:Temperature",
    "eubat:StateOfHealth, eubat:StateOfHealth",
    "https://ref.openepcis.org/extensions/eu/battery/StateOfHealth, https://ref.openepcis.org/extensions/eu/battery/StateOfHealth",
    "https://example.com/gs1/Thing, https://example.com/gs1/Thing"
  })
  @DisplayName("JSON->XML prefixes only bare GS1 sensor types with gs1:")
  void xmlSensorType(final String json, final String xml) {
    assertEquals(xml, SensorReport.toXmlSensorType(json));
  }

  @ParameterizedTest(name = "XML {0} -> JSON {1}")
  @CsvSource({
    "gs1:Temperature, Temperature",
    "gs1:MT-Temperature, Temperature",
    "gs1:AT-RelativeHumidity, RelativeHumidity",
    "gs1:AT-Humidity, gs1:Humidity",
    "https://ref.gs1.org/voc/Voltage, Voltage",
    "https://gs1.org/voc/Voltage, Voltage",
    "gs1:EffectiveDoseRate, gs1:EffectiveDoseRate",
    "https://gs1.org/voc/Molar_concentration, gs1:Molar_concentration",
    "eubat:StateOfHealth, eubat:StateOfHealth",
    "https://ref.openepcis.org/extensions/eu/battery/StateOfHealth, https://ref.openepcis.org/extensions/eu/battery/StateOfHealth"
  })
  @DisplayName("XML->JSON strips the gs1: prefix of standard GS1 sensor types only")
  void jsonSensorType(final String xml, final String json) {
    assertEquals(json, SensorReport.toJsonSensorType(xml));
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "0.000212, 0.000212",
    "2.12E-4, 0.000212",
    "25.0, 25",
    "25.50, 25.5",
    "12345678.9, 12345678.9",
    "-0.0005, -0.0005"
  })
  @DisplayName("Decimals are written as plain decimals without exponent or trailing zeros")
  void plainDecimal(final String in, final String out) {
    assertEquals(out, new PlainDecimalAdapter().marshal(Double.valueOf(in)));
  }

  @Test
  @DisplayName("A sensorReport with an extension type and a small value round-trips JSON->XML->JSON unchanged")
  void roundTrip() throws Exception {
    final SensorReport report = new SensorReport();
    report.setType(URI.create("eubat:InitialCellInternalResistance"));
    report.setValue(0.000212);
    report.setComponent("https://www.example.com/components/cell-11");

    final JAXBContext ctx = JAXBContext.newInstance(SensorReport.class);
    final Marshaller m = ctx.createMarshaller();
    final StringWriter xml = new StringWriter();
    m.marshal(new JAXBElement<>(new QName("sensorReport"), SensorReport.class, report), xml);

    final String out = xml.toString();
    assertTrue(out.contains("type=\"eubat:InitialCellInternalResistance\""), out);
    assertTrue(out.contains("value=\"0.000212\""), out);
    assertFalse(out.contains("gs1:eubat"), out);
    assertFalse(out.contains("E-4"), out);
    assertFalse(out.contains("example:https"), out);

    final SensorReport back =
        ctx.createUnmarshaller()
            .unmarshal(new StreamSource(new StringReader(out)), SensorReport.class)
            .getValue();
    assertEquals(URI.create("eubat:InitialCellInternalResistance"), back.getType());
    assertEquals(0.000212, back.getValue());
    assertEquals("https://www.example.com/components/cell-11", back.getComponent());
  }

  @Test
  void prefixedComponentStaysAsWritten() {
    final SensorReport report = new SensorReport();
    report.setComponent("example:x");

    // XML -> JSON: the user prefix must stay, a bare "x" would mean the CBV term Comp-x
    report.afterUnmarshal(null, null);
    assertEquals("example:x", report.getComponent());
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
          "x, https://ref.gs1.org/cbv/Comp-x",
          "spherical_radius, https://ref.gs1.org/cbv/Comp-spherical_radius",
          "future_term, https://ref.gs1.org/cbv/Comp-future_term",
          "cbv:Comp-x, cbv:Comp-x",
          "https://ref.gs1.org/cbv/Comp-x, https://ref.gs1.org/cbv/Comp-x",
          "ex:x, ex:x",
          "https://example.com/comp/x, https://example.com/comp/x",
          "urn:example:comp:x, urn:example:comp:x"
  })
  void componentForXml(final String json, final String xml) {
    final SensorReport report = new SensorReport();
    report.setComponent(json);

    // JSON -> XML: a bare term is a CBV component and gets its CBV URI, a URI or CURIE stays as written
    report.beforeMarshal(null);
    assertEquals(xml, report.getComponent());
  }

  @Test
  void extensionAttributeKeepsItsPrefix() {
    final ConversionNamespaceContext context = new ConversionNamespaceContext();
    context.populateDocumentNamespaces("https://example.com/ns/", "ex");
    final SensorReport report = new SensorReport();
    report.setNamespaceContext(context);
    report.setAnyAttributes(new HashMap<>(Map.of(
            new QName("https://example.com/ns/", "meta"), "m1",
            new QName("https://ref.gs1.org/voc/", "attr"), "g")));

    // XML -> JSON: the declared prefix and the standard gs1 prefix, never one derived from the URI (ns:, voc:)
    report.afterUnmarshal(null, null);
    assertEquals(Map.of("ex:meta", "m1", "gs1:attr", "g"), report.getUserExtensions());
  }

  /** A marshaller without a CustomExtensionAdapter (the REST layer's) still writes user extensions. */
  @Test
  void userExtensionsMarshalWithoutAnAdapter() throws Exception {
    final SensorElementList element = new SensorElementList();
    element.setUserExtensions(new java.util.HashMap<>(Map.of("example:someUserField", "abc123")));
    final ReadPoint readPoint = new ReadPoint();
    readPoint.setId(URI.create("urn:epc:id:sgln:4023333.00000.0"));
    readPoint.setUserExtensions(new java.util.HashMap<>(Map.of("example:gs1ES", "(414)4023333000000")));
    final StringWriter xml = new StringWriter();
    final Marshaller m = JAXBContext.newInstance(SensorElementList.class, ReadPoint.class).createMarshaller();
    m.marshal(new JAXBElement<>(new QName("sensorElement"), SensorElementList.class, element), xml);
    m.marshal(new JAXBElement<>(new QName("readPoint"), ReadPoint.class, readPoint), xml);
    assertTrue(xml.toString().contains("abc123"), xml.toString());
    assertTrue(xml.toString().contains("(414)4023333000000"), xml.toString());
  }
}
