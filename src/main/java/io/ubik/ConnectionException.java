/*
 * Copyright 2026 UBIK inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.ubik;

/**
 * No answer came: the network failed, or the timeout passed. The status code
 * is 0. The API may have received the request, so a change may have been made.
 */
public class ConnectionException extends UBIKException {

  private static final long serialVersionUID = 1L;

  public ConnectionException(String message, String requestId, Throwable cause) {
    super(message, 0, requestId, cause);
  }
}
