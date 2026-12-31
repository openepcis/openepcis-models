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

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.openepcis.constants.EPCIS;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBElement;
import jakarta.xml.bind.JAXBException;
import org.eclipse.persistence.jaxb.JAXBContextFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.xml.namespace.QName;
import javax.xml.transform.stream.StreamSource;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EPCIS 2.1 and CBV 2.1 content in the event classes, which are the same for 2.0 and 2.1. */
class Epcis21ContentTest {

  private static final ObjectMapper JSON =
      new ObjectMapper()
          .registerModule(new JavaTimeModule())
          .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE);

  private static final String EVENT =
      """
      {"type": "ObjectEvent", "eventTime": "2026-01-01T10:00:00Z", "eventTimeZoneOffset": "+00:00",
       "action": "OBSERVE", %s}
      """;

  private static JAXBContext jaxb;

  @BeforeAll
  static void createJaxbContext() throws JAXBException {
    jaxb = JAXBContextFactory.createContext(new Class[] {ObjectEvent.class}, Map.of());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        // one link, one object, and a list with every kind of entry
        "\"https://id.gs1.org/01/09521141123454/21/1\"",
        "{\"id\": \"https://id.gs1.org/01/09521141123454/10/A1\", \"netContent\": {\"value\": 5.50}}",
        "[\"https://id.gs1.org/414/9521141123454\", {\"id\": \"urn:epc:id:sgtin:9521141.012345.1\"},"
            + " {\"@id\": \"https://id.gs1.org/01/09521141123454\", \"ex:list\": [1, true, \"x\"]}]"
      })
  void masterDataAvailableForStaysTheSameInJson(final String value) throws Exception {
    // 2.1 uses the plain name, 2.0 needs the gs1: prefix
    for (final String name : EPCIS.MASTER_DATA_AVAILABLE_FOR_NAMES) {
      final JsonNode input = JSON.readTree(EVENT.formatted("\"" + name + "\": " + value));
      final EPCISEvent event = JSON.treeToValue(input, EPCISEvent.class);

      assertEquals(input.get(name), JSON.readTree(JSON.writeValueAsString(event)).get(name));
    }
  }

  @Test
  void plainMasterDataAvailableForIsNotWrittenToXml() throws Exception {
    final String entry = "{\"id\": \"https://id.gs1.org/01/09521141123454/21/1\"}";
    final ObjectEvent event = event("\"masterDataAvailableFor\": [%1$s], \"gs1:masterDataAvailableFor\": [%1$s], \"note\": \"kept\"".formatted(entry));
    final String xml = toXml(event);

    assertFalse(xml.contains("<masterDataAvailableFor"), xml);
    // the 2.0 form with the gs1 namespace is an extension like any other
    assertTrue(xml.contains(":masterDataAvailableFor"), xml);
    assertTrue(xml.contains("kept"), xml);
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"ObjectEvent", "AggregationEvent", "TransactionEvent", "TransformationEvent", "AssociationEvent"})
  void timeFieldsFollowTheOrderOfTheSchemas(final String type) throws Exception {
    final String json = EVENT.formatted("\"recordTime\": \"2026-01-01T11:00:00Z\", \"eventID\": \"urn:uuid:1\"");
    final EPCISEvent event = JSON.readValue(json.replace("ObjectEvent", type), EPCISEvent.class);

    assertOrder(event, "eventTime", "recordTime", "eventTimeZoneOffset", "eventID");
  }

  @Test
  void queryResultFollowsTheOrderOfTheSchemas() throws Exception {
    final EpcisQueryResult result = new EpcisQueryResult("s1", "q1", null, new QueryResultsBody(List.of()));

    assertOrder(result, "queryName", "subscriptionID", "resultsBody");
  }

  @ParameterizedTest(name = "bizStep {0}")
  @ValueSource(strings = {"cleaning", "entering", "exiting", "notifying", "releasing"})
  void newBizStep(final String word) throws Exception {
    final ObjectEvent event = event("\"bizStep\": \"" + word + "\"");
    final String xml = toXml(event);
    assertTrue(xml.contains(">urn:epcglobal:cbv:bizstep:" + word + "<"), xml);
    assertEquals(word, fromXml(xml).getBizStep());
  }

  @ParameterizedTest(name = "disposition {0}")
  @ValueSource(
      strings = {
        "delivered", "delivered_signed", "delivered_unattended", "delivered_unattended_safe",
        "held", "released", "subject_to_regulation"
      })
  void newDisposition(final String word) throws Exception {
    final ObjectEvent event =
        event(
            "\"disposition\": \"%1$s\", \"persistentDisposition\": {\"set\": [\"%1$s\"]}"
                .formatted(word));
    final String xml = toXml(event);
    assertTrue(xml.contains("<disposition>urn:epcglobal:cbv:disp:" + word + "<"), xml);
    assertTrue(xml.contains("<set>urn:epcglobal:cbv:disp:" + word + "<"), xml);

    final ObjectEvent read = fromXml(xml);
    assertEquals(word, read.getDisposition());
    assertEquals(List.of(word), read.getPersistentDisposition().getSet());
  }

  @ParameterizedTest(name = "business transaction type {0}")
  @ValueSource(strings = "sto")
  void newBusinessTransactionType(final String word) throws Exception {
    final ObjectEvent event = event("\"bizTransactionList\": [{\"type\": \"" + word + "\", \"bizTransaction\": \"urn:x:1\"}]");
    final String xml = toXml(event);
    assertTrue(xml.contains("\"urn:epcglobal:cbv:btt:" + word + "\""), xml);
    assertEquals(word, fromXml(xml).getBizTransactionList().get(0).getType());
  }

  /** The XSD requires this order. JSON has no order, there it only keeps the output uniform. */
  @SuppressWarnings("unchecked")
  private static <T> void assertOrder(final T value, final String... fields) throws Exception {
    final Class<T> type = (Class<T>) value.getClass();
    final StringWriter xml = new StringWriter();
    JAXBContextFactory.createContext(new Class[] {type}, Map.of())
        .createMarshaller()
        .marshal(new JAXBElement<>(new QName("test"), type, value), xml);
    final Pattern names = Pattern.compile("[<\"](" + String.join("|", fields) + ")[/>\"]");

    for (final String output : List.of(xml.toString(), JSON.writeValueAsString(value))) {
      assertEquals(List.of(fields), names.matcher(output).results().map(field -> field.group(1)).toList(), output);
    }
  }

  private static ObjectEvent event(final String field) throws Exception {
    return (ObjectEvent) JSON.readValue(EVENT.formatted(field), EPCISEvent.class);
  }

  private static String toXml(final ObjectEvent event) throws JAXBException {
    final StringWriter xml = new StringWriter();
    jaxb.createMarshaller().marshal(new JAXBElement<>(new QName("ObjectEvent"), ObjectEvent.class, event), xml);
    return xml.toString();
  }

  private static ObjectEvent fromXml(final String xml) throws JAXBException {
    return jaxb.createUnmarshaller()
        .unmarshal(new StreamSource(new StringReader(xml)), ObjectEvent.class)
        .getValue();
  }
}
