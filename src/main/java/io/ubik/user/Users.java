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
package io.ubik.user;

import com.google.gson.JsonObject;
import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Transport;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

/**
 * The users of your organization. Get it with {@code client.users()}.
 *
 * <p>Reading them needs no right: every API key can.
 */
public final class Users {

  private final Transport transport;

  /** Internal: get this service with {@code client.users()}. */
  public Users(Transport transport) {
    this.transport = transport;
  }

  private static String scope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  /**
   * Searches the users by text, as typed in a search box: the first 100
   * matches, best first, and how many match in all. To go through every user,
   * use {@link #list()}.
   *
   * @param q the text to search for; spaces at both ends are ignored (the API removes them)
   * @throws IllegalArgumentException before sending, when q is empty or only spaces
   * @throws UBIKException for any refusal or a network error
   */
  public ListUserResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (isBlank(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("q", q);
    return transport
        .send(ApiRequest.of("POST", "/api/v1/auth/user/search", scope(orgId)).json(body.toString()))
        .check()
        .parse(ListUserResponse.class);
  }

  /**
   * The first page of the users, by email ascending: every user with a right in
   * the organization, invited users who haven't signed in yet included. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetUserResponse> list() {
    return list(ListUserRequest.newBuilder().build());
  }

  /**
   * The first page of the users the request selects, in its order. Use {@link
   * Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetUserResponse> list(ListUserRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One user, by email.
   *
   * @param email the user's email, as typed: the API ignores its case
   * @throws IllegalArgumentException before sending, when the email is empty, or when its base64
   *     holds a /, which the API can't read (only with a ?, a DEL or a non-ASCII character)
   * @throws io.ubik.NotFoundException when no user of the organization has this email
   * @throws UBIKException for any other refusal or a network error
   */
  public GetUserResponse get(String email) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/auth/user/" + emailSegment(email), scope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetUserResponse.class);
  }

  private Page<GetUserResponse> listPage(ListUserRequest request, int page) {
    String orgId = transport.getOrgId();
    ListUserResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/auth/user/list", scope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListUserResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }

  /**
   * The email as the path wants it: the standard base64 of its UTF-8 bytes, with = padding, not
   * percent-encoded (the API decodes no percent-encoding).
   */
  static String emailSegment(String email) {
    Objects.requireNonNull(email, "email");
    if (email.isEmpty()) {
      throw new IllegalArgumentException("email can't be empty");
    }
    String encoded = Base64.getEncoder().encodeToString(email.getBytes(StandardCharsets.UTF_8));
    if (encoded.indexOf('/') >= 0) {
      throw new IllegalArgumentException(
          "The API can't read the email \"" + email + "\": its base64 holds a /");
    }
    return encoded;
  }

  /** Whether text is only spaces, as Go's strings.TrimSpace sees them (the API's trim). */
  static boolean isBlank(String text) {
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      boolean space =
          c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r' || c == '\u0085'
              || Character.isSpaceChar(c);
      if (!space) {
        return false;
      }
    }
    return true;
  }
}
