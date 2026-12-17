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

package io.ubik.internal;

import com.google.gson.JsonParseException;
import io.ubik.NotFoundException;
import io.ubik.PermissionDeniedException;
import io.ubik.UBIKException;

/** The API's answer, read whole. Internal: not part of this library's API. */
public final class ApiResponse {

  private final int statusCode;
  private final String body;
  private final String requestId;

  ApiResponse(int statusCode, String body, String requestId) {
    this.statusCode = statusCode;
    this.body = body == null ? "" : body;
    this.requestId = requestId;
  }

  public int getStatusCode() {
    return statusCode;
  }

  /** The body without the spaces around it. */
  public String getText() {
    return body.trim();
  }

  /** The UBIK-Req-Id the request was sent with. */
  public String getRequestId() {
    return requestId;
  }

  boolean isSuccess() {
    return statusCode >= 200 && statusCode < 300;
  }

  /**
   * Throws the exception for an answer outside 2xx.
   *
   * @return this answer
   * @throws NotFoundException for 404
   * @throws PermissionDeniedException for 403
   * @throws UBIKException for any other status
   */
  public ApiResponse check() {
    if (isSuccess()) {
      return this;
    }
    String text = getText();
    String message = text.isEmpty() ? "HTTP " + statusCode : "HTTP " + statusCode + ": " + text;
    switch (statusCode) {
      case 403:
        throw new PermissionDeniedException(message, requestId);
      case 404:
        throw new NotFoundException(message, requestId);
      default:
        throw new UBIKException(message, statusCode, requestId, null);
    }
  }

  /** The body's JSON as a type. */
  public <T> T parse(Class<T> type) {
    T value;
    try {
      value = Json.GSON.fromJson(body, type);
    } catch (JsonParseException e) {
      throw new UBIKException("The response isn't valid JSON", statusCode, requestId, e);
    }
    if (value == null) {
      throw new UBIKException("The response is empty", statusCode, requestId, null);
    }
    return value;
  }
}
