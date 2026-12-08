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
package io.openepcis.model.epcis.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.openepcis.model.rest.ProblemResponseBody;
import io.openepcis.model.rest.exception.RESTExceptionMapper;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.Test;

/** RFC 9457, section 5: an unexpected exception tells the client nothing of itself. */
class UnexpectedExceptionTest {

  @Test
  void anUnexpectedExceptionIsAnImplementationExceptionWithAnInstanceIdOnly() {
    final RuntimeException internal = new RuntimeException(
        "method [POST], host [https://opensearch-epc-is:9200], URI [/epcis-event%2A/_search/point_in_time]");
    final RestResponse<ProblemResponseBody> response = new RESTExceptionMapper().mapException(internal, null);
    final ProblemResponseBody body = response.getEntity();
    assertEquals(500, response.getStatus());
    assertEquals("epcisException:ImplementationException", body.getType());
    assertTrue(body.getInstance().startsWith("urn:uuid:"), body.getInstance());
    assertEquals("An internal error occurred. It is logged under " + body.getInstance() + ".", body.getDetail());
    assertFalse(body.getDetail().contains("opensearch") || body.getType().contains("RuntimeException"));
  }
}
