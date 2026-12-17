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

package io.ubik.extension;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The extensions of your organization. Get it with {@code client.extensions()}.
 *
 * <p>Reading them needs no right: every API key can. Adding, updating and
 * removing need the right "Extensions: Read / Write". A key without it is
 * refused when the client gets its access token, before the call: a
 * {@link UBIKException} with status 400 whose message names
 * {@code invalid_scope}.
 */
public final class Extensions {

  private final Transport transport;

  /** Internal: get this service with {@code client.extensions()}. */
  public Extensions(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw extension:" + orgId + ":rw";
  }

  /**
   * Searches the extensions by text, as typed in a search box: the first 100
   * matches, and how many match in all. To go through every extension, use
   * {@link #list()}.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public ListExtensionResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/extension/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(ListExtensionResponse.class);
  }

  /**
   * The first page of the extensions, by number ascending, 100 per page. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetExtensionResponse> list() {
    return list(ListExtensionRequest.newBuilder().build());
  }

  /**
   * The first page of the extensions the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetExtensionResponse> list(ListExtensionRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One extension: its phones, transfers, business hours, holidays, mailbox,
   * owners and announcement.
   *
   * @throws io.ubik.NotFoundException when the extension doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetExtensionResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/extension/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetExtensionResponse.class);
  }

  /**
   * Adds an extension. It starts open all week, with no phone to ring, no
   * transfer, its own mailbox, no holiday and no announcement: change it with
   * {@link #update}.
   *
   * @return the extension, as added
   * @throws UBIKException with status 409 when your organization already has an extension with
   *     this number; 400 and the reason for a value the API refuses; for any other refusal or a
   *     network error
   */
  public GetExtensionResponse add(AddExtensionRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("POST", "/api/v1/extension", writeScope(orgId)).json(request.toJson(orgId)))
        .check()
        .parse(GetExtensionResponse.class);
  }

  /**
   * Changes the settings of an extension the request sets; every other one
   * stays as it is. Nothing changes when the API refuses the update.
   *
   * @return the extension, as updated
   * @throws io.ubik.NotFoundException when the extension doesn't exist in this organization
   * @throws UBIKException with status 400 and the reason for a setting the API refuses; for any
   *     other refusal or a network error
   */
  public GetExtensionResponse update(String id, UpdateExtensionRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("PATCH", "/api/v1/extension/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(GetExtensionResponse.class);
  }

  /**
   * Removes an extension and its audio files (greetings, recorded name,
   * announcement). It can't be undone.
   *
   * @throws io.ubik.NotFoundException when the extension doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("DELETE", "/api/v1/extension/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .query("org_id", orgId))
        .check();
  }

  private Page<GetExtensionResponse> listPage(ListExtensionRequest request, int page) {
    String orgId = transport.getOrgId();
    ListExtensionResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/extension/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListExtensionResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
