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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Query results of today: schemaVersion 2.0 and the GS1 context link, for every 2.0 version. */
class EPCISQueryDocumentVersionTest {

  private static final String BASE = "https://ref.gs1.org/standards/epcis/";
  private static final String LIVE = BASE + "epcis-context.jsonld";

  @ParameterizedTest(name = "highest version {0}, captured with {1} -> {2}")
  @CsvSource({
    // highest version of the service, version in the captured link, version in the answer
    "none,  live,  live",
    "none,  2.0.0, 2.0.0",
    "none,  2.0.1, 2.0.1",
    "2.0.0, live,  live",
    "2.0.0, 2.0.0, live",
    "2.0.0, 2.0.1, 2.0.1",
    "2.0.1, live,  live",
    "2.0.1, 2.0.0, live",
    "2.0.1, 2.0.1, live",
    "2.0.1, 2.1.0, 2.1.0"
  })
  void contextLinkAndSchemaVersion(final String max, final String captured, final String expected) {
    final ObjectEvent event = new ObjectEvent();
    event.setContextInfo(new ArrayList<>(List.of(link(captured))));

    final EPCISQueryDocument document = document(event, "none".equals(max) ? Optional.empty() : Optional.of(max));
    assertEquals(List.of(link(expected)), document.getContext());
    assertEquals("2.0", document.getSchemaVersion());
  }

  private static String link(final String version) {
    return "live".equals(version) ? LIVE : BASE + version + "/epcis-context.jsonld";
  }

  private static EPCISQueryDocument document(final EPCISEvent event, final Optional<String> max) {
    final EpcisQueryResult result = EpcisQueryResult.builder().resultsBody(new QueryResultsBody(List.of(event))).build();
    return new EPCISQueryDocument(new EPCISQueryBody(result), max);
  }
}
