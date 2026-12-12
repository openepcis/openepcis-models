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
package io.openepcis.model.rest.exception;

import io.openepcis.core.exception.MarshallingException;
import io.openepcis.core.exception.ResourceNotFoundException;
import io.openepcis.core.exception.SchemaValidationException;
import java.util.Map;
import java.util.Set;

/**
 * The problem types of EPCIS 2.0 (Table 12-9 and the OpenAPI document of the REST binding). A
 * client tells errors apart by these names, so a problem response carries one of them and never
 * the name of the Java exception behind it: GET /events/{unknown} answers NoSuchResourceException,
 * whether the code threw NoEventFoundException or ResourceNotFoundException.
 */
public final class EpcisProblemTypes {

  /** The problem type names the standard defines, without the epcisException: prefix. */
  public static final String CAPTURE_LIMIT_EXCEEDED_EXCEPTION = "CaptureLimitExceededException";
  public static final String IMPLEMENTATION_EXCEPTION = "ImplementationException";
  public static final String NO_SUCH_NAME_EXCEPTION = "NoSuchNameException";
  public static final String NO_SUCH_RESOURCE_EXCEPTION = "NoSuchResourceException";
  public static final String NOT_ACCEPTABLE_EXCEPTION = "NotAcceptableException";
  public static final String QUERY_PARAMETER_EXCEPTION = "QueryParameterException";
  public static final String QUERY_TOO_COMPLEX_EXCEPTION = "QueryTooComplexException";
  public static final String QUERY_TOO_LARGE_EXCEPTION = "QueryTooLargeException";
  public static final String QUERY_VALIDATION_EXCEPTION = "QueryValidationException";
  public static final String RESOURCE_ALREADY_EXISTS_EXCEPTION = "ResourceAlreadyExistsException";
  public static final String SECURITY_EXCEPTION = "SecurityException";
  public static final String SUBSCRIPTION_CONTROLS_EXCEPTION = "SubscriptionControlsException";
  public static final String URI_TOO_LONG_EXCEPTION = "URITooLongException";
  public static final String UNSUPPORTED_MEDIA_TYPE_EXCEPTION = "UnsupportedMediaTypeException";
  public static final String VALIDATION_EXCEPTION = "ValidationException";

  /** The names the standard defines. */
  public static final Set<String> STANDARD = Set.of(
      CAPTURE_LIMIT_EXCEEDED_EXCEPTION,
      IMPLEMENTATION_EXCEPTION,
      NO_SUCH_NAME_EXCEPTION,
      NO_SUCH_RESOURCE_EXCEPTION,
      NOT_ACCEPTABLE_EXCEPTION,
      QUERY_PARAMETER_EXCEPTION,
      QUERY_TOO_COMPLEX_EXCEPTION,
      QUERY_TOO_LARGE_EXCEPTION,
      QUERY_VALIDATION_EXCEPTION,
      RESOURCE_ALREADY_EXISTS_EXCEPTION,
      SECURITY_EXCEPTION,
      SUBSCRIPTION_CONTROLS_EXCEPTION,
      URI_TOO_LONG_EXCEPTION,
      UNSUPPORTED_MEDIA_TYPE_EXCEPTION,
      VALIDATION_EXCEPTION);

  /**
   * Exceptions of this code base, JAX-RS and Java whose meaning has a name in the standard. Those of
   * openepcis-model-epcis and JAX-RS are named, not referenced: neither is a dependency of this module.
   */
  private static final Map<String, String> ALIASES = Map.ofEntries(
      Map.entry("NoEventFoundException", NO_SUCH_RESOURCE_EXCEPTION),
      Map.entry(ResourceNotFoundException.class.getSimpleName(), NO_SUCH_RESOURCE_EXCEPTION),
      Map.entry("NoSubscriptionFoundException", NO_SUCH_RESOURCE_EXCEPTION),
      Map.entry("NoSuchEventTypeException", NO_SUCH_RESOURCE_EXCEPTION),
      Map.entry("NotFoundException", NO_SUCH_RESOURCE_EXCEPTION),
      Map.entry("NotSupportedException", UNSUPPORTED_MEDIA_TYPE_EXCEPTION),
      Map.entry("IUnsupportedMediaTypeException", UNSUPPORTED_MEDIA_TYPE_EXCEPTION),
      Map.entry("NotAcceptedException", NOT_ACCEPTABLE_EXCEPTION),
      Map.entry(MarshallingException.class.getSimpleName(), NOT_ACCEPTABLE_EXCEPTION),
      Map.entry("CaptureValidationException", VALIDATION_EXCEPTION),
      Map.entry(SchemaValidationException.class.getSimpleName(), VALIDATION_EXCEPTION),
      Map.entry("SubscribeNotPermittedException", SECURITY_EXCEPTION),
      Map.entry("NotAuthorizedException", SECURITY_EXCEPTION),
      Map.entry("ForbiddenException", SECURITY_EXCEPTION),
      Map.entry("DuplicateNameException", RESOURCE_ALREADY_EXISTS_EXCEPTION));

  private EpcisProblemTypes() {}

  /** RFC 9457, section 4.2.1: the type of a problem that has no other meaning than its status. */
  public static final String ABOUT_BLANK = "about:blank";

  /**
   * The standard problem type for a type a mapper set and the status it answers with. A name the
   * standard has is kept; a known alias is translated; otherwise the status decides. A status the
   * standard gives no name (405, 429) gets {@value #ABOUT_BLANK}, never a name of our own in the
   * standard's prefix.
   */
  public static String standardize(final String type, final int status) {
    String name = type == null ? "" : type.trim();
    if (name.startsWith(RESTExceptionMessages.EPCIS_EXCEPTIONS)) {
      name = name.substring(RESTExceptionMessages.EPCIS_EXCEPTIONS.length());
    }
    if (STANDARD.contains(name)) {
      return RESTExceptionMessages.EPCIS_EXCEPTIONS + name;
    }
    final String alias = ALIASES.get(name);
    if (alias != null) {
      return RESTExceptionMessages.EPCIS_EXCEPTIONS + alias;
    }
    final String byStatus = forStatus(status);
    if (byStatus != null) {
      return RESTExceptionMessages.EPCIS_EXCEPTIONS + byStatus;
    }
    return ABOUT_BLANK;
  }

  static String forStatus(final int status) {
    if (status >= 500) {
      return IMPLEMENTATION_EXCEPTION;
    }
    return switch (status) {
      case 400 -> VALIDATION_EXCEPTION;
      case 401, 403 -> SECURITY_EXCEPTION;
      case 404 -> NO_SUCH_RESOURCE_EXCEPTION;
      case 406 -> NOT_ACCEPTABLE_EXCEPTION;
      case 409 -> RESOURCE_ALREADY_EXISTS_EXCEPTION;
      case 413 -> QUERY_TOO_LARGE_EXCEPTION;
      case 414 -> URI_TOO_LONG_EXCEPTION;
      case 415 -> UNSUPPORTED_MEDIA_TYPE_EXCEPTION;
      default -> null;
    };
  }
}
