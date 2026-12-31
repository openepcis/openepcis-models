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

import io.openepcis.constants.EPCIS;
import io.openepcis.constants.EPCISVersion;
import io.openepcis.identifiers.converter.util.ConverterUtil;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The bare CBV term of a value read from XML (bizStep, disposition, types of bizTransaction,
 * source, destination and error reason, persistent disposition).
 *
 * <p>Only a value written exactly in a standard form becomes its bare term: the URN, the Web URI or
 * the cbv: CURIE. Anything else is a URI of its own and stays as captured; URIs are compared
 * case-sensitively (RFC 3986). The translator matches the prefixes ignoring case, so
 * https://ref.gs1.org/cbv/Bizstep-sensor_reporting became sensor_reporting from XML while the same
 * event in JSON kept it, and the two were stored differently and hashed differently.
 */
public final class CbvTerms {

  private static final Set<String> WEB_URI_PREFIXES =
      Set.of(
          EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX,
          EPCIS.DISPOSITION_WEBURI_CBV_PREFIX,
          EPCIS.BIZ_TRANSACTION_WEBURI_CBV_PREFIX,
          EPCIS.SRC_DEST_WEBURI_CBV_PREFIX,
          EPCIS.ERR_REASON_WEBURI_CBV_PREFIX);

  private static final Set<String> STANDARD_PREFIXES =
      Stream.concat(
              Stream.concat(
                  WEB_URI_PREFIXES.stream(),
                  WEB_URI_PREFIXES.stream()
                      .map(p -> EPCIS.DEFAULT_CURIE_PREFIX + p.substring(EPCIS.GS1_CBV_DOMAIN.length()))),
              Stream.of(
                  EPCIS.BIZ_STEP_URN_PREFIX,
                  EPCIS.DISPOSITION_URN_PREFIX,
                  EPCIS.BIZ_TRANSACTION_URN_PREFIX,
                  EPCIS.SRC_DEST_URN_PREFIX,
                  EPCIS.ERROR_REASON_URN_PREFIX))
          .collect(Collectors.toUnmodifiableSet());

  // CBV terms by the EPCIS version that added them, as Web URI
  private static final Map<EPCISVersion, Set<String>> ADDED_TERMS =
      Map.of(
          EPCISVersion.VERSION_2_1_0,
          Set.of(
              EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX + "cleaning",
              EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX + "entering",
              EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX + "exiting",
              EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX + "notifying",
              EPCIS.BIZ_STEP_WEBURI_CBV_PREFIX + "releasing",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "delivered",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "delivered_signed",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "delivered_unattended",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "delivered_unattended_safe",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "held",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "released",
              EPCIS.DISPOSITION_WEBURI_CBV_PREFIX + "subject_to_regulation",
              EPCIS.BIZ_TRANSACTION_WEBURI_CBV_PREFIX + "sto"));

  private CbvTerms() {}

  /** The bare term if {@code value} is a standard form of one, otherwise {@code value} itself. */
  public static String bare(final String value) {
    final String bare = ConverterUtil.toBareStringVocabulary(value);
    if (value == null || bare == null || bare.equals(value) || !value.endsWith(bare)) {
      return value;
    }
    return STANDARD_PREFIXES.contains(value.substring(0, value.length() - bare.length())) ? bare : value;
  }

  /**
   * The value as the JSON of an EPCIS 2.x version writes it. A bare term that the version does not
   * know yet becomes its Web URI. From 2.1 on JSON has only the bare term.
   *
   * @param webUriPrefix Web URI prefix of the field, e.g. {@link EPCIS#BIZ_STEP_WEBURI_CBV_PREFIX}
   */
  public static String forJson(final String value, final String webUriPrefix, final EPCISVersion version) {
    final boolean addedLater =
        ADDED_TERMS.entrySet().stream()
            .anyMatch(
                added ->
                    added.getKey().compareTo(version) > 0
                        && added.getValue().contains(webUriPrefix + value));
    if (addedLater) {
      return webUriPrefix + value;
    }
    return version.compareTo(EPCISVersion.VERSION_2_1_0) >= 0 ? bare(value) : value;
  }
}
