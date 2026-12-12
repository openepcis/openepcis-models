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
package io.openepcis.model.rest.exception;

import io.openepcis.model.rest.ProblemResponseBody;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * The one way an exception mapper answers: RFC 9457 problem details, as {@value #PROBLEM_JSON} or,
 * for a client that asks for XML, as {@value #PROBLEM_XML}, the two types the GS1 EPCIS 2.0
 * OpenAPI gives its error responses.
 *
 * <p>A mapper that left the type open had it negotiated against the resource's success types, so
 * the same problem body went out as application/json, application/ld+json (without being JSON-LD)
 * or even text/html for a 406. RFC 9110 (section 15.5) lets an error disregard Accept, so only
 * the format family follows the client: the first of its acceptable types, in its preference
 * order, that names JSON or XML decides; anything else, a wildcard or no Accept header gets JSON.
 */
public final class ProblemResponses {

  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ProblemResponses.class);

  /** RFC 9457, section 3. */
  public static final String PROBLEM_JSON = "application/problem+json";

  /** RFC 9457, appendix B; the body is the EPCIS {@code EPCISException} element. */
  public static final String PROBLEM_XML = "application/problem+xml";

  private ProblemResponses() {}

  public static RestResponse<ProblemResponseBody> of(final Response.StatusType status, final ProblemResponseBody body, final HttpHeaders headers) {
    // a client tells errors apart by the problem types of the standard, never by our class names
    body.setType(EpcisProblemTypes.standardize(body.getType(), status.getStatusCode()));
    if (status.getStatusCode() == 500 && body.getInstance() == null) {
      // A server fault tells the client nothing of its cause, whose message may name hosts,
      // indices or shards (RFC 9457, section 5); the cause is logged under the instance id.
      final String instance = "urn:uuid:" + UUID.randomUUID();
      log.error("{}: {}", instance, body.getDetail());
      body.setInstance(instance);
      body.setDetail("An internal error occurred. It is logged under " + instance + ".");
    }
    // the format follows Accept, so a cache must keep the JSON and the XML answer apart (RFC 9110 12.5.5)
    return RestResponse.ResponseBuilder.create(status, body).type(mediaType(headers)).header(HttpHeaders.VARY, HttpHeaders.ACCEPT).build();
  }

  /** {@value #PROBLEM_XML} when the client prefers XML to JSON, {@value #PROBLEM_JSON} otherwise. */
  static String mediaType(final HttpHeaders headers) {
    final List<MediaType> accepted;
    try {
      accepted = headers == null ? List.of() : headers.getAcceptableMediaTypes();
    } catch (RuntimeException unparsable) {
      return PROBLEM_JSON;
    }
    for (final MediaType type : accepted) {
      if (type.isWildcardType()) {
        return PROBLEM_JSON;
      }
      final String subtype = type.getSubtype().toLowerCase(Locale.ROOT);
      if (subtype.equals("json") || subtype.endsWith("+json") || type.isWildcardSubtype() && "application".equalsIgnoreCase(type.getType())) {
        return PROBLEM_JSON;
      }
      if (subtype.equals("xml") || subtype.endsWith("+xml") && !subtype.equals("xhtml+xml")) {
        return PROBLEM_XML;
      }
    }
    return PROBLEM_JSON;
  }
}
