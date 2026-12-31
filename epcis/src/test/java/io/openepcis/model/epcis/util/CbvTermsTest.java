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
package io.openepcis.model.epcis.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.openepcis.constants.EPCIS;
import io.openepcis.constants.EPCISVersion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CbvTermsTest {

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({
    "urn:epcglobal:cbv:bizstep:shipping, shipping",
    "https://ref.gs1.org/cbv/BizStep-shipping, shipping",
    "cbv:BizStep-shipping, shipping",
    "https://ref.gs1.org/cbv/Disp-in_transit, in_transit",
    "https://ref.gs1.org/cbv/BTT-po, po",
    "urn:epcglobal:cbv:sdt:owning_party, owning_party",
    "shipping, shipping",
    // a URI of its own, however close to a standard form, stays as captured
    "https://ref.gs1.org/cbv/Bizstep-sensor_reporting, https://ref.gs1.org/cbv/Bizstep-sensor_reporting",
    "https://example.com/bizstep/x-y, https://example.com/bizstep/x-y"
  })
  void bareOnlyForExactStandardForms(final String value, final String expected) {
    assertEquals(expected, CbvTerms.bare(value));
  }

  @ParameterizedTest(name = "{0} in JSON {1} -> {2}")
  @CsvSource({
    "cleaning, VERSION_2_0_0, https://ref.gs1.org/cbv/BizStep-cleaning",
    "cleaning, VERSION_2_0_1, https://ref.gs1.org/cbv/BizStep-cleaning",
    "cleaning, VERSION_2_1_0, cleaning",
    "https://ref.gs1.org/cbv/BizStep-cleaning, VERSION_2_0_0, https://ref.gs1.org/cbv/BizStep-cleaning",
    "https://ref.gs1.org/cbv/BizStep-cleaning, VERSION_2_1_0, cleaning",
    "shipping, VERSION_2_0_0, shipping",
    "https://ref.gs1.org/cbv/BizStep-shipping, VERSION_2_0_0, https://ref.gs1.org/cbv/BizStep-shipping",
    "https://ref.gs1.org/cbv/BizStep-shipping, VERSION_2_1_0, shipping",
    // a new disposition is not a bizStep, and an own value stays as captured
    "held, VERSION_2_0_0, held",
    "https://example.com/my, VERSION_2_1_0, https://example.com/my",
    ", VERSION_2_0_0,",
    ", VERSION_2_1_0,"
  })
  void jsonFormFollowsTheVersion(
      final String value, final EPCISVersion version, final String expected) {
    assertEquals(
        expected, CbvTerms.forJson(value, EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX, version));
  }
}
