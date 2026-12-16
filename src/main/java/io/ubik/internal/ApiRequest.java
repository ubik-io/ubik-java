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

import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** One API call to send. Internal: not part of this library's API. */
public final class ApiRequest {

  private final String method;
  private final String path;
  private final String scope;
  private final Map<String, String> headers = new LinkedHashMap<>();
  private final StringBuilder query = new StringBuilder();
  private BodyPublisher body = BodyPublishers.noBody();
  private Duration timeout;

  private ApiRequest(String method, String path, String scope) {
    this.method = method;
    this.path = path;
    this.scope = scope;
  }

  /**
   * A request without a body.
   *
   * @param path the path under the host, its ids written with {@link #segment}
   * @param scope the scope the access token must hold
   */
  public static ApiRequest of(String method, String path, String scope) {
    return new ApiRequest(method, path, scope);
  }

  /** Adds a query value. */
  public ApiRequest query(String name, String value) {
    query.append(query.length() == 0 ? '?' : '&').append(encode(name)).append('=').append(encode(value));
    return this;
  }

  /** Sends this JSON. */
  public ApiRequest json(String json) {
    return content("application/json", BodyPublishers.ofString(json, StandardCharsets.UTF_8));
  }

  /** Sends this content. After a 401 it is sent again, so body must give it more than once. */
  public ApiRequest content(String contentType, BodyPublisher body) {
    this.body = body;
    return header("Content-Type", contentType);
  }

  /** Adds a header. */
  public ApiRequest header(String name, String value) {
    headers.put(name, value);
    return this;
  }

  /** Replaces the client's timeout, for example for an upload. */
  public ApiRequest timeout(Duration timeout) {
    this.timeout = timeout;
    return this;
  }

  /**
   * An id as one path segment, encoded.
   *
   * @param name the parameter's name, for the exception
   * @throws IllegalArgumentException when it is empty, or "." or "..", which would change the path
   */
  public static String segment(String value, String name) {
    Objects.requireNonNull(value, name);
    if (value.isEmpty()) {
      throw new IllegalArgumentException(name + " can't be empty");
    }
    if (value.equals(".") || value.equals("..")) {
      throw new IllegalArgumentException(name + " can't be \"" + value + "\"");
    }
    return encode(value);
  }

  String scope() {
    return scope;
  }

  Duration timeoutOr(Duration other) {
    return timeout == null ? other : timeout;
  }

  String pathAndQuery() {
    return path + query;
  }

  void applyTo(HttpRequest.Builder builder) {
    builder.method(method, body);
    headers.forEach(builder::setHeader);
  }

  private static String encode(String value) {
    return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
  }
}
