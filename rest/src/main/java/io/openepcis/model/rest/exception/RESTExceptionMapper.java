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

import static io.openepcis.model.rest.exception.RESTExceptionMessages.*;
import io.openepcis.model.rest.exception.ProblemResponses;
import io.openepcis.core.exception.*;
import io.openepcis.core.exception.SecurityException;
import io.openepcis.model.rest.ProblemResponseBody;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.HttpHeaders;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class RESTExceptionMapper {
  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RESTExceptionMapper.class);

  /**
   * An exception no other mapper knows: a fault of the server, answered as an EPCIS
   * ImplementationException (500). The client learns nothing of the exception itself, whose
   * message may name hosts, URIs, indices or classes (RFC 9457, section 5); it gets an
   * {@code instance} id under which the exception is logged.
   */
  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final Exception exception, final HttpHeaders headers) {
    final String instance = "urn:uuid:" + java.util.UUID.randomUUID();
    log.error("{}: {}", instance, exception.getMessage(), exception);
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + "ImplementationException");
    responseBody.setTitle(RestResponse.Status.INTERNAL_SERVER_ERROR.getReasonPhrase());
    responseBody.setStatus(500);
    responseBody.setDetail("An internal error occurred. It is logged under " + instance + ".");
    responseBody.setInstance(instance);
    return ProblemResponses.of(RestResponse.Status.INTERNAL_SERVER_ERROR, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final WebApplicationException exception, final HttpHeaders headers) {
    log.debug(exception.getMessage(), exception);
    final ProblemResponseBody responseBody = ProblemResponseBody.fromException(exception);
    return ProblemResponses.of(exception.getResponse().getStatusInfo(), responseBody, headers);
  }

  public static RestResponse<ProblemResponseBody> createResponse(final Throwable exception, RestResponse.Status status, final HttpHeaders headers) {
    final ProblemResponseBody responseBody = ProblemResponseBody.fromException(exception, status);
    return ProblemResponses.of(status, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final InvalidURIException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(INVALID_URI);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final SecurityException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(ACCESS_DENIED);
    responseBody.setStatus(401);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.UNAUTHORIZED, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final ResourceNotFoundException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(RESOURCE_DOES_NOT_EXIST);
    responseBody.setStatus(404);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_FOUND, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final ImplementationException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    log.error(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(SERVER_SIDE_ERROR_OCCURRED);
    responseBody.setStatus(500);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.INTERNAL_SERVER_ERROR, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final MarshallingException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(ERROR_IN_DATA_FORMAT);
    responseBody.setStatus(406);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_ACCEPTABLE, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final SchemaValidationException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(VALIDATION_FAILED);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final java.lang.SecurityException exception, final HttpHeaders headers) {
    log.error(exception.getMessage(), exception);
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(exception.getClass().getSimpleName());
    responseBody.title(ACCESS_DENIED);
    responseBody.setStatus(401);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.UNAUTHORIZED, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final ResourceAlreadyExistsException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EpcisProblemTypes.RESOURCE_ALREADY_EXISTS_EXCEPTION);
    responseBody.title(RESOURCE_ALREADY_EXISTS);
    responseBody.setStatus(409);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.CONFLICT, responseBody, headers);
  }
}
