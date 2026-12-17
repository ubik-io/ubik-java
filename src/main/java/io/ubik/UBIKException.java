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
 * A call failed: the UBIK API refused it, couldn't be reached
 * ({@link ConnectionException}), or the call stopped on this side.
 */
public class UBIKException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  private final int statusCode;
  private final String requestId;

  /**
   * @param message what went wrong
   * @param statusCode the HTTP status, or 0 when there was no response
   * @param cause the underlying error, or null
   */
  public UBIKException(String message, int statusCode, Throwable cause) {
    this(message, statusCode, "", cause);
  }

  /**
   * @param message what went wrong
   * @param statusCode the HTTP status, or 0 when there was no response
   * @param requestId the UBIK-Req-Id the request was sent with, or ""
   * @param cause the underlying error, or null
   */
  public UBIKException(String message, int statusCode, String requestId, Throwable cause) {
    super(message, cause);
    this.statusCode = statusCode;
    this.requestId = requestId;
  }

  /**
   * The HTTP status of the response, or 0 when there was none or the call
   * stopped on this side: the thread was interrupted, or a downloaded file
   * couldn't be written.
   */
  public int getStatusCode() {
    return statusCode;
  }

  /**
   * The id this library sent with the request, in the UBIK-Req-Id header:
   * give it to UBIK support to find the request. When getting the access token
   * failed, the token request's. "" when no request was sent, and for a file
   * downloaded from a link.
   */
  public String getRequestId() {
    return requestId;
  }
}
