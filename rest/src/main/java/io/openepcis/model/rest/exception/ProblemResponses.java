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
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.RestResponse;

/**
 * The one way an exception mapper answers: RFC 9457 problem details, always as
 * {@value #PROBLEM_JSON}.
 *
 * <p>A mapper that left the type open had it negotiated against the request's Accept header, so
 * the same problem body went out as application/json, application/ld+json (without being JSON-LD)
 * or even text/html for a 406. RFC 9457 defines the problem document's media type, and RFC 9110
 * (section 15.5) lets an error response disregard Accept, so the type is fixed here.
 */
public final class ProblemResponses {

  /** RFC 9457, section 3. */
  public static final String PROBLEM_JSON = "application/problem+json";

  private ProblemResponses() {}

  public static RestResponse<ProblemResponseBody> of(final Response.StatusType status, final ProblemResponseBody body) {
    return RestResponse.ResponseBuilder.create(status, body).type(PROBLEM_JSON).build();
  }
}
