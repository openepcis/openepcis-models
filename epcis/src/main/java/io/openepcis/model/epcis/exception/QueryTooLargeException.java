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

/** The result would exceed the limit the client or the server set: 413 (EPCIS 2.0, Table 12-9). */
public class QueryTooLargeException extends EPCISException {

  public QueryTooLargeException(String msg) {
    super(msg, 413);
  }

  public QueryTooLargeException(String msg, Throwable cause) {
    super(msg, 413, cause);
  }
}
