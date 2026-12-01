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

import jakarta.xml.bind.annotation.adapters.XmlAdapter;
import java.math.BigDecimal;

/**
 * Writes a Double as a plain decimal without exponent and without trailing zeros (0.000212, not
 * 2.12E-4; 25, not 25.0). The default JAXB printer uses Double.toString, which switches to
 * exponent notation below 10^-3 and above 10^7; a JSON source value of 0.000212 then reaches the
 * XML as 2.12E-4, and every consumer that compares lexical forms (event hash pre-hash strings,
 * diffs, signatures) sees a different value.
 */
public class PlainDecimalAdapter extends XmlAdapter<String, Double> {

  @Override
  public String marshal(final Double v) {
    if (v == null) {
      return null;
    }
    if (v.isNaN() || v.isInfinite()) {
      return v.toString();
    }
    return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
  }

  @Override
  public Double unmarshal(final String v) {
    return v == null ? null : Double.valueOf(v.trim());
  }
}
