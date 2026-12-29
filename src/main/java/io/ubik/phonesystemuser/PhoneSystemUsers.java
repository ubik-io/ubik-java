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
package io.ubik.phonesystemuser;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The phone system's users: the people of your organization its phones and
 * extensions belong to. Get it with {@code client.phoneSystemUsers()}.
 *
 * <p>They aren't the login accounts people sign in to UBIK with, which are
 * {@code client.users()}: a phone system user may be linked to one, or have
 * none.
 *
 * <p>Reading them needs no right: every API key can. Only an administrator
 * adds, changes or removes one, in UBIK.
 */
public final class PhoneSystemUsers {

  private final Transport transport;

  /** Internal: get this service with {@code client.phoneSystemUsers()}. */
  public PhoneSystemUsers(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  /**
   * Searches the phone system users by text, as typed in a search box: the
   * first 100 matches, and how many match in all. To go through every user,
   * use {@link #list()}.
   *
   * <p>In this answer, the language is always empty, the call recording add-on
   * always false and its time always 0, whatever the user's: read them with
   * {@link #get} or {@link #list()}.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public ListUserResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/user/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(ListUserResponse.class);
  }

  /**
   * The first page of the phone system users, by name. Use {@link
   * Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetUserResponse> list() {
    return list(ListUserRequest.newBuilder().build());
  }

  /**
   * The first page of the phone system users the request selects, in its
   * order. Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetUserResponse> list(ListUserRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One phone system user: its name, its language, its login account, its
   * call recording add-on and its billing identity.
   *
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when the user doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetUserResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/user/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetUserResponse.class);
  }

  private Page<GetUserResponse> listPage(ListUserRequest request, int page) {
    String orgId = transport.getOrgId();
    ListUserResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/user/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListUserResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
