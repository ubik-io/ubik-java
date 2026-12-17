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

package io.ubik.ivr;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The virtual receptionists of your organization. Get it with {@code client.ivr()}.
 *
 * <p>Reading them needs no right: every API key can. Adding, updating and removing need the
 * right "Virtual receptionists: Read / Write". A key without it is refused when the client gets
 * its access token, before the call: a {@link UBIKException} with status 400 whose message names
 * {@code invalid_scope}.
 */
public final class Ivr {

  private final Transport transport;

  /** Internal: get this service with {@code client.ivr()}. */
  public Ivr(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw ivr:" + orgId + ":rw";
  }

  /**
   * Searches the virtual receptionists by text, as typed in a search box: the first 100 matches,
   * and how many match in all. To go through every virtual receptionist, use {@link #list()}.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public ListIvrResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/ivr/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(ListIvrResponse.class);
  }

  /**
   * The first page of the virtual receptionists, by creation time ascending, 100 per page. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetIvrResponse> list() {
    return list(ListIvrRequest.newBuilder().build());
  }

  /**
   * The first page of the virtual receptionists the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetIvrResponse> list(ListIvrRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One virtual receptionist: its greeting, its language, where each key sends the caller, and
   * what happens when no key is pressed.
   *
   * @throws io.ubik.NotFoundException when the virtual receptionist doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetIvrResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/ivr/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetIvrResponse.class);
  }

  /**
   * Adds a virtual receptionist. It starts with every key DISABLED (the caller hears that the
   * option is invalid) and extension dialing on. It plays its greeting once, waits 5 seconds for a
   * key, then hangs up (HANGUP): change it with {@link #update}.
   *
   * @return the virtual receptionist, as added
   * @throws UBIKException with status 400 and the reason for a value the API refuses (an empty
   *     description, a greeting that isn't a converted audio file of your organization); for any
   *     other refusal or a network error
   */
  public GetIvrResponse add(AddIvrRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("POST", "/api/v1/ivr", writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(GetIvrResponse.class);
  }

  /**
   * Changes the settings the request sets; every other one stays as it is. Each key of the
   * incoming calls is changed on its own. A replaced greeting is deleted. Nothing changes when
   * the API refuses the update.
   *
   * @return the virtual receptionist, as updated
   * @throws io.ubik.NotFoundException when the virtual receptionist doesn't exist in this organization
   * @throws UBIKException with status 400 and the reason for a setting the API refuses; for any
   *     other refusal or a network error
   */
  public GetIvrResponse update(String id, UpdateIvrRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("PATCH", "/api/v1/ivr/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(GetIvrResponse.class);
  }

  /**
   * Removes a virtual receptionist and its greeting. It can't be undone. The options of the other
   * virtual receptionists that sent callers to it become DISABLED.
   *
   * @throws io.ubik.NotFoundException when the virtual receptionist doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("DELETE", "/api/v1/ivr/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .query("org_id", orgId))
        .check();
  }

  private Page<GetIvrResponse> listPage(ListIvrRequest request, int page) {
    String orgId = transport.getOrgId();
    ListIvrResponse body =
        transport
            .send(ApiRequest.of("POST", "/api/v1/ivr/list", readScope(orgId)).json(request.toJson(orgId, page)))
            .check()
            .parse(ListIvrResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
