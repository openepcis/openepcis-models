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

import static io.openepcis.model.epcis.exception.ExceptionMessages.*;
import io.openepcis.model.rest.exception.ProblemResponses;
import io.openepcis.model.rest.exception.EpcisProblemTypes;
import io.openepcis.model.rest.ProblemResponseBody;
import jakarta.ws.rs.core.HttpHeaders;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

public class EPCISExceptionMapper {
  private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EPCISExceptionMapper.class);

  // Declared before its parent QueryValidationException so the more specific mapper wins.
  // A named query whose name is taken is not a malformed request: nothing about the body is
  // wrong, the name is simply in use. EPCIS 2.0 answers that with 409 and the problem type
  // ResourceAlreadyExistsException, and a client that means to replace a query needs to tell
  // 409 apart from the 400 it gets for a genuinely invalid one.
  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final DuplicateNameException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + EpcisProblemTypes.RESOURCE_ALREADY_EXISTS_EXCEPTION);
    responseBody.title(RESOURCE_ALREADY_EXISTS);
    responseBody.setStatus(409);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.CONFLICT, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final QueryValidationException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(VALIDATION_FAILED);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final QueryParameterException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(QUERY_PARAMS_NOT_AS_EXPECTED);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final UnsupportedMediaTypeException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title("Unsupported Media Type");
    responseBody.setStatus(415);
    responseBody.setDetail(exception.getMessage());
    // Was BAD_REQUEST, which contradicted the 415 in the body of the very same response.
    return ProblemResponses.of(RestResponse.Status.UNSUPPORTED_MEDIA_TYPE, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final SubscribeNotPermittedException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(SUBSCRIPTION_DENIED);
    // The response is 403; the body said 400.
    responseBody.setStatus(403);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.FORBIDDEN, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final SubscriptionControlsException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(INVALID_SUBSCRIPTION_CONTROL);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final CaptureValidationException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(VALIDATION_FAILED);
    responseBody.setStatus(400);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.BAD_REQUEST, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final NoSubscriptionFoundException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(NO_SUBSCRIPTION_FOUND);
    responseBody.setStatus(404);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_FOUND, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final NoSuchEventTypeException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(INVALID_EVENT_TYPE);
    responseBody.setStatus(404);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_FOUND, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final EPCISException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title("REST Exception");
    responseBody.setStatus(exception.getStatus());
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.fromStatusCode(exception.getStatus()), responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final QueryTooLargeException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(SEARCH_RESULT_SIZE_TOO_LARGE_NARROW_DOWN_THE_SEARCH_CRITERIA);
    responseBody.setStatus(exception.getStatus());
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.fromStatusCode(exception.getStatus()), responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final NoSuchNameException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(RESOURCE_NOT_FOUND);
    responseBody.setStatus(404);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_FOUND, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final NoEventFoundException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(RESOURCE_NOT_FOUND);
    responseBody.setStatus(404);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_FOUND, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final NotAcceptedException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(SERVER_CANT_RETURN_RESPONSE_AS_EXPECTED);
    responseBody.setStatus(406);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_ACCEPTABLE, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final CaptureLimitExceededException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(CAPTURE_PAYLOAD_TOO_LARGE);
    responseBody.setStatus(413);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.PAYLOAD_TOO_LARGE, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final UnsupportedQueryParameterException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(EPCIS_EXCEPTIONS + exception.getClass().getSimpleName());
    responseBody.title(exception.getMessage());
    responseBody.setStatus(501);
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.NOT_IMPLEMENTED, responseBody, headers);
  }

  @ServerExceptionMapper
  public final RestResponse<ProblemResponseBody> mapException(final PersistenceException exception, final HttpHeaders headers) {
    log.info(exception.getMessage());
    final ProblemResponseBody responseBody = new ProblemResponseBody();
    responseBody.setType(RestResponse.Status.INTERNAL_SERVER_ERROR.toString());
    responseBody.title(exception.getClass().getSimpleName());
    responseBody.setStatus(RestResponse.Status.INTERNAL_SERVER_ERROR.getStatusCode());
    responseBody.setDetail(exception.getMessage());
    return ProblemResponses.of(RestResponse.Status.INTERNAL_SERVER_ERROR, responseBody, headers);
  }
}
