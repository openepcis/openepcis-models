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
package io.openepcis.model.epcis.format.convert;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.openepcis.constants.EPCIS;
import io.openepcis.model.epcis.EPCISEvent;
import io.openepcis.model.epcis.ObjectEvent;
import io.openepcis.model.epcis.format.CBVFormat;
import io.openepcis.model.epcis.format.EPCFormat;
import io.openepcis.model.epcis.format.FormatPreference;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Identifier format inside extensions, and the CBV format of the words added in CBV 2.1. */
class ExtensionIdentifierFormatTest {

  private static final String DL = "https://id.gs1.org/01/09521141123454";

  @ParameterizedTest(name = "{0} {1} as {2}")
  @CsvSource({
    "ex:product, " + DL + "/21/1,  Always_EPC_URN,          urn:epc:id:sgtin:9521141.012345.1",
    "ex:product, " + DL + "/21/1,  Always_GS1_Digital_Link, " + DL + "/21/1",
    "ex:product, " + DL + "/21/1,  Never_Translates,        " + DL + "/21/1",
    // lot, GTIN and @id of an extension are not translated
    "ex:product, " + DL + "/10/A1, Always_EPC_URN,          " + DL + "/10/A1",
    "ex:product, " + DL + ",       Always_EPC_URN,          " + DL,
    "@id,        " + DL + "/21/1,  Always_EPC_URN,          " + DL + "/21/1",
    "ex:link,    https://example.com/certificate/1, Always_EPC_URN, https://example.com/certificate/1"
  })
  void extension(final String name, final String value, final EPCFormat format, final String expected) {
    final ObjectEvent event = ObjectEvent.objectEventBuilder().userExtensions(Map.of("ex:info", Map.of(name, value))).build();
    final EPCISEvent translated = EventFormatConverter.translate(event, FormatPreference.getInstance(format, CBVFormat.Never_Translates), null);

    assertEquals(Map.of("ex:info", Map.of(name, expected)), translated.getUserExtensions());
  }

  @ParameterizedTest(name = "{0} as {1}: {2}")
  @CsvSource({
    // serial, lot, GTIN, location, web page
    DL + "/21/1,                             Always_EPC_URN,          urn:epc:id:sgtin:9521141.012345.1",
    DL + "/10/A1,                            Always_EPC_URN,          urn:epc:class:lgtin:9521141.012345.A1",
    DL + ",                                  Always_EPC_URN,          urn:epc:idpat:sgtin:9521141.012345.*",
    "https://id.gs1.org/414/9521141123454,   Always_EPC_URN,          urn:epc:id:sgln:9521141.12345.0",
    "https://example.com/product/1,          Always_EPC_URN,          https://example.com/product/1",
    "urn:epc:id:sgtin:9521141.012345.1,      Always_GS1_Digital_Link, " + DL + "/21/1",
    "urn:epc:class:lgtin:9521141.012345.A1,  Always_GS1_Digital_Link, " + DL + "/10/A1",
    "urn:epc:idpat:sgtin:9521141.012345.*,   Always_GS1_Digital_Link, " + DL,
    "urn:epc:class:lgtin:9521141.012345.A1,  No_Preference,           " + DL + "/10/A1",
    DL + "/10/A1,                            Never_Translates,        " + DL + "/10/A1"
  })
  void masterDataAvailableFor(final String captured, final EPCFormat format, final String expected) {
    for (final String name : EPCIS.MASTER_DATA_AVAILABLE_FOR_NAMES) {
      // an entry is a plain link or an object with id, @id or gs1:id; its other fields stay as they are
      final ObjectEvent event = ObjectEvent.objectEventBuilder().userExtensions(Map.of(name, entries(captured))).build();
      final EPCISEvent translated = EventFormatConverter.translate(event, FormatPreference.getInstance(format, CBVFormat.Never_Translates), null);

      assertEquals(Map.of(name, entries(expected)), translated.getUserExtensions());
    }
  }

  private static List<Object> entries(final String identifier) {
    return List.of(identifier, Map.of("id", identifier, "ex:lot", DL + "/10/A1"), Map.of("@id", identifier, "netContent", 5), Map.of("gs1:id", identifier));
  }

  @ParameterizedTest(name = "{0}: {1} {2}")
  @CsvSource({
    "Always_URN,     urn:epcglobal:cbv:bizstep:cleaning,      urn:epcglobal:cbv:disp:held",
    "Always_Web_URI, https://ref.gs1.org/cbv/BizStep-cleaning, https://ref.gs1.org/cbv/Disp-held"
  })
  void newCbvWords(final CBVFormat format, final String bizStep, final String disposition) {
    final ObjectEvent event = ObjectEvent.objectEventBuilder().bizStep("cleaning").disposition("held").build();
    final EPCISEvent translated = EventFormatConverter.translate(event, FormatPreference.getInstance(EPCFormat.Never_Translates, format), null);

    assertEquals(bizStep, translated.getBizStep());
    assertEquals(disposition, translated.getDisposition());
  }
}
