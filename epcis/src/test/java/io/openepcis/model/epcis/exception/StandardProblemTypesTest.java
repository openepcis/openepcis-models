/*
 * Copyright 2022-2026 benelog GmbH & Co. KG
 *
 *     Licensed under the Apache License, Version 2.0 (the "License");
 *     you may not use this file except in compliance with the License.
 *     You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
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
import io.openepcis.model.rest.exception.EpcisProblemTypes;
import io.openepcis.model.rest.exception.ProblemResponses;
import io.openepcis.model.rest.exception.RESTExceptionMessages;
import jakarta.ws.rs.NotSupportedException;
import org.jboss.resteasy.reactive.RestResponse;
import org.junit.jupiter.api.Test;

/** Problem responses carry the names of EPCIS 2.0, Table 12-9, never our class names. */
class StandardProblemTypesTest {

  private static String type(final String set, final RestResponse.Status status) {
    final ProblemResponseBody body = new ProblemResponseBody();
    body.setType(set);
    return ProblemResponses.of(status, body, null).getEntity().getType();
  }

  @Test
  void unknownResourcesAreNoSuchResource() {
    assertEquals("epcisException:NoSuchResourceException", type("epcisException:NoEventFoundException", RestResponse.Status.NOT_FOUND));
    assertEquals("epcisException:NoSuchResourceException", type("epcisException:ResourceNotFoundException", RestResponse.Status.NOT_FOUND));
    assertEquals("epcisException:NoSuchResourceException", type("epcisException:NoSuchEventTypeException", RestResponse.Status.NOT_FOUND));
  }

  @Test
  void jaxRsExceptionsGetStandardNames() {
    final ProblemResponseBody body = ProblemResponseBody.fromException(new NotSupportedException());
    assertEquals("epcisException:UnsupportedMediaTypeException", body.getType());
    assertEquals(415, body.getStatus());
  }

  @Test
  void standardNamesAndPrefixAreKept() {
    assertEquals("epcisException:QueryParameterException", type("epcisException:QueryParameterException", RestResponse.Status.BAD_REQUEST));
    assertEquals("epcisException:ResourceAlreadyExistsException", type("ResourceAlreadyExistsException", RestResponse.Status.CONFLICT));
    assertEquals("epcisException:SecurityException", type("SecurityException", RestResponse.Status.UNAUTHORIZED));
  }

  @Test
  void statusDecidesForUnknownNames() {
    assertEquals("epcisException:ImplementationException", type("StoreBusyException", RestResponse.Status.SERVICE_UNAVAILABLE));
    assertEquals("epcisException:ValidationException", type("CaptureValidationException", RestResponse.Status.BAD_REQUEST));
    assertEquals("epcisException:NotAcceptableException", type("NotAcceptedException", RestResponse.Status.NOT_ACCEPTABLE));
  }

  @Test
  void queryTooLargeIs413() {
    assertEquals(413, new QueryTooLargeException("too many").getStatus());
  }

  @Test
  void everyAliasLeadsToAStandardName() {
    for (final String name : new String[] {"NoSubscriptionFoundException", "SubscribeNotPermittedException", "DuplicateNameException", "MarshallingException", "SchemaValidationException", "NoSuchEventTypeException"}) {
      final String standardized = EpcisProblemTypes.standardize(name, 400);
      assertTrue(EpcisProblemTypes.STANDARD.contains(standardized.substring(RESTExceptionMessages.EPCIS_EXCEPTIONS.length())), name + " -> " + standardized);
    }
  }

  @Test
  void statusesWithoutAStandardNameAreAboutBlank() {
    assertEquals(EpcisProblemTypes.ABOUT_BLANK, type("NotAllowedException", RestResponse.Status.METHOD_NOT_ALLOWED));
    assertEquals(EpcisProblemTypes.ABOUT_BLANK, type("RateLimitExceededException", RestResponse.Status.TOO_MANY_REQUESTS));
    assertEquals(EpcisProblemTypes.ABOUT_BLANK, type(null, RestResponse.Status.METHOD_NOT_ALLOWED));
  }

  @Test
  void unsupportedQueryParameterAt501IsImplementationException() {
    assertEquals("epcisException:ImplementationException", type("epcisException:UnsupportedQueryParameterException", RestResponse.Status.NOT_IMPLEMENTED));
  }

  @Test
  void serverFaultsAre500WithoutTheirCause() {
    final QueryExecutionException fault = new QueryExecutionException("all shards failed on opensearch-0");
    assertEquals(500, fault.getStatus());
    final ProblemResponseBody body = new ProblemResponseBody();
    body.setType("epcisException:QueryExecutionException");
    body.setDetail(fault.getMessage());
    final ProblemResponseBody answered = ProblemResponses.of(RestResponse.Status.INTERNAL_SERVER_ERROR, body, null).getEntity();
    assertEquals("epcisException:ImplementationException", answered.getType());
    assertFalse(answered.getDetail().contains("opensearch"));
    assertTrue(answered.getInstance().startsWith("urn:uuid:"));
  }
}
