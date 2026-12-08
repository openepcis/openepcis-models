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
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.openepcis.model.rest.exception.RESTExceptionMapper;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * RFC 9457: every problem answer of every exception mapper is problem details, as
 * application/problem+xml for a client that prefers XML and application/problem+json for every
 * other, the two types of the GS1 EPCIS 2.0 OpenAPI. Each mapper method is called with its own
 * exception type, so a mapper added later that forgets the media type fails here.
 */
class ProblemMediaTypeTest {

    /** The Accept header's types in the client's preference order, as HttpHeaders hands them out; "-" for none. */
    @ParameterizedTest(name = "Accept {0} -> {1}")
    @CsvSource(delimiter = '|', value = {
        "-                                  | application/problem+json",
        "*/*                                | application/problem+json",
        "application/json                   | application/problem+json",
        "application/ld+json                | application/problem+json",
        "application/problem+json           | application/problem+json",
        "application/xml                    | application/problem+xml",
        "text/xml                           | application/problem+xml",
        "application/problem+xml            | application/problem+xml",
        "application/json, application/xml  | application/problem+json",
        "application/xml, application/json  | application/problem+xml",
        "text/html, application/xml         | application/problem+xml",
        "application/xhtml+xml, */*         | application/problem+json",
        "text/html                          | application/problem+json"})
    void everyMapperAnswersProblemDetailsInTheClientsFamily(final String accept, final String expected) throws Exception {
        final HttpHeaders headers = headers(accept.equals("-") ? List.of()
                : Arrays.stream(accept.split(",")).map(String::trim).map(MediaType::valueOf).toList());
        final List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (Object mapper : List.of(new EPCISExceptionMapper(), new RESTExceptionMapper())) {
            for (Method m : mapper.getClass().getDeclaredMethods()) {
                if (!m.isAnnotationPresent(ServerExceptionMapper.class)) {
                    continue;
                }
                if (m.getParameterCount() != 2 || m.getParameterTypes()[1] != HttpHeaders.class) {
                    wrong.add(m + ": takes no HttpHeaders, so it cannot follow the client");
                    continue;
                }
                final Throwable exception = instance(m.getParameterTypes()[0]);
                if (exception == null) {
                    wrong.add(m + ": no way to build its exception for the test");
                    continue;
                }
                final RestResponse<?> response = (RestResponse<?>) m.invoke(mapper, exception, headers);
                checked++;
                if (!"Accept".equals(String.valueOf(response.getHeaders().getFirst("Vary")))) {
                    wrong.add(mapper.getClass().getSimpleName() + "#" + m.getName() + ": no Vary: Accept");
                }
                if (!expected.equals(String.valueOf(response.getMediaType()))) {
                    wrong.add(mapper.getClass().getSimpleName() + "#" + m.getName() + "("
                            + exception.getClass().getSimpleName() + ") -> " + response.getMediaType());
                }
            }
        }
        assertTrue(checked > 20, "expected the mappers of both classes, checked " + checked);
        assertEquals(List.of(), wrong);
    }

    private static HttpHeaders headers(final List<MediaType> accepted) {
        return (HttpHeaders) Proxy.newProxyInstance(HttpHeaders.class.getClassLoader(), new Class<?>[] {HttpHeaders.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getAcceptableMediaTypes")) {
                        return accepted;
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    /** The exception built from a message, or with no arguments, or null if neither exists. */
    private static Throwable instance(final Class<?> type) throws Exception {
        if (type == Exception.class || type == Throwable.class) {
            return new IllegalStateException("test");
        }
        if (type == EPCISException.class) {
            return new EPCISException("test", 429); // a status passed through from the store
        }
        if (type == jakarta.ws.rs.WebApplicationException.class) {
            return new jakarta.ws.rs.NotAcceptableException("test");
        }
        for (Constructor<?> c : type.getConstructors()) {
            if (c.getParameterCount() == 1 && c.getParameterTypes()[0] == String.class) {
                return (Throwable) c.newInstance("test");
            }
        }
        for (Constructor<?> c : type.getConstructors()) {
            if (c.getParameterCount() == 0) {
                return (Throwable) c.newInstance();
            }
        }
        return null;
    }
}
