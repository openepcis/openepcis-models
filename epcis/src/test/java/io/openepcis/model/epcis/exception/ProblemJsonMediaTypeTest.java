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
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RFC 9457: every problem answer of every exception mapper is application/problem+json, whatever
 * the request accepted. Each mapper method is called with its own exception type, so a mapper
 * added later that forgets the media type fails here.
 */
class ProblemJsonMediaTypeTest {

    @Test
    @DisplayName("every exception mapper answers application/problem+json")
    void everyMapperAnswersProblemJson() throws Exception {
        final List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (Object mapper : List.of(new EPCISExceptionMapper(), new RESTExceptionMapper())) {
            for (Method m : mapper.getClass().getDeclaredMethods()) {
                if (!m.isAnnotationPresent(ServerExceptionMapper.class) || m.getParameterCount() != 1) {
                    continue;
                }
                final Throwable exception = instance(m.getParameterTypes()[0]);
                if (exception == null) {
                    wrong.add(m + ": no way to build its exception for the test");
                    continue;
                }
                final RestResponse<?> response = (RestResponse<?>) m.invoke(mapper, exception);
                checked++;
                if (!"application/problem+json".equals(String.valueOf(response.getMediaType()))) {
                    wrong.add(mapper.getClass().getSimpleName() + "#" + m.getName() + "("
                            + exception.getClass().getSimpleName() + ") -> " + response.getMediaType());
                }
            }
        }
        assertTrue(checked > 20, "expected the mappers of both classes, checked " + checked);
        assertEquals(List.of(), wrong);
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
