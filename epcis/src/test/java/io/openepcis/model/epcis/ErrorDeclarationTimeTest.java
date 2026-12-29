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

import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.OffsetDateTime;
import java.util.Map;
import javax.xml.namespace.QName;
import javax.xml.transform.stream.StreamSource;
import org.eclipse.persistence.jaxb.JAXBContextFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The declarationTime of an error declaration keeps its time zone and its seconds in XML. */
class ErrorDeclarationTimeTest {

  // several time zones, so the test does not depend on the time zone of the machine
  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "2026-01-01T10:00:00Z",
        "2026-01-01T10:00:00+05:30",
        "2026-01-01T10:20:30.123-03:00"
      })
  void staysTheSameInXml(final String time) throws Exception {
    final JAXBContext jaxb =
        JAXBContextFactory.createContext(new Class[] {ObjectEvent.class}, Map.of());
    final String element = "<declarationTime>" + time + "</declarationTime>";

    final ObjectEvent event =
        jaxb.createUnmarshaller()
            .unmarshal(
                new StreamSource(
                    new StringReader(
                        "<ObjectEvent><errorDeclaration>"
                            + element
                            + "</errorDeclaration></ObjectEvent>")),
                ObjectEvent.class)
            .getValue();
    assertEquals(OffsetDateTime.parse(time), event.getErrorDeclaration().getDeclarationTime());

    final StringWriter xml = new StringWriter();
    jaxb.createMarshaller()
        .marshal(new JAXBElement<>(new QName("ObjectEvent"), ObjectEvent.class, event), xml);
    assertTrue(xml.toString().contains(element), xml.toString());
  }
}
