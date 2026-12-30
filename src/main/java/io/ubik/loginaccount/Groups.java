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
package io.ubik.loginaccount;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * Your organization's groups. A group is a set of login accounts that can own
 * users, phones, extensions and so on: its members may change what it owns.
 * Get it with {@code client.groups()}.
 *
 * <p>Reading them needs no right: every API key can. Only an administrator
 * adds, changes or removes one, in UBIK.
 */
public final class Groups {

  private final Transport transport;

  /** Internal: get this service with {@code client.groups()}. */
  public Groups(Transport transport) {
    this.transport = transport;
  }

  /**
   * Lists every group, by name.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GroupInList> list() {
    return list(ListGroupRequest.newBuilder().build());
  }

  /**
   * Lists the groups that match the request.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GroupInList> list(ListGroupRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * Gets one group, with its members.
   *
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when it doesn't exist in the organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetGroupResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/auth/group/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetGroupResponse.class);
  }

  private Page<GroupInList> listPage(ListGroupRequest request, int page) {
    String orgId = transport.getOrgId();
    ListGroupResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/auth/group/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListGroupResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }
}
