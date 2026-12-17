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
package io.ubik.phone;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The phones of your organization. Get it with {@code client.phones()}.
 *
 * <p>Reading them needs no right: every API key can. Adding, updating and
 * removing need the right "Phones: Read / Write".
 */
public final class Phones {

  private final Transport transport;

  /** Internal: get this service with {@code client.phones()}. */
  public Phones(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw phone:" + orgId + ":rw";
  }

  /**
   * Searches the phones by text, as typed in a search box: the first 100
   * matches, and how many match in all. To go through every phone, use
   * {@link #list()}.
   *
   * @param q the text to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public PublicListPhoneResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/phone/profile/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(PublicListPhoneResponse.class);
  }

  /**
   * The first page of the phones, by description ascending. Use {@link
   * Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<PublicGetPhoneResponse> list() {
    return list(ListPhoneRequest.newBuilder().build());
  }

  /**
   * The first page of the phones the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<PublicGetPhoneResponse> list(ListPhoneRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One phone: its music on hold, its user, its caller IDs, its address, its
   * call recording settings, where it is registered and the keep-alive
   * answers of each registered device.
   *
   * @throws io.ubik.NotFoundException when the phone doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public PublicGetPhoneResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/phone/profile/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(PublicGetPhoneResponse.class);
  }

  /**
   * Adds a SIP phone. It starts with no user, the default music on hold,
   * anonymous caller IDs, no address, call recording off and no announcement:
   * change it with {@link #update}.
   *
   * @return the phone, as added
   * @throws io.ubik.PermissionDeniedException when the key lacks "Phones: Read / Write"
   * @throws UBIKException with status 400 and the reason for a description the API refuses; for
   *     any other refusal or a network error
   */
  public AddPhoneResponse add(AddPhoneRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("POST", "/api/v1/phone/profile", writeScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(AddPhoneResponse.class);
  }

  /**
   * Changes the settings of a phone the request sets; every other one stays as
   * it is.
   *
   * @return the phone, as updated
   * @throws io.ubik.NotFoundException when the phone doesn't exist in this organization
   * @throws io.ubik.PermissionDeniedException when the key lacks "Phones: Read / Write"
   * @throws UBIKException with status 400 and the reason for a setting the API refuses (or the
   *     emergency call centre's reason for an address); 409 when call recording is turned on for a
   *     phone without a user, or whose user doesn't have the call recording add-on; 503 when the
   *     emergency call centre couldn't be reached to check the address, and nothing was changed;
   *     for any other refusal or a network error
   */
  public PublicGetPhoneResponse update(String id, UpdatePhoneRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("PATCH", "/api/v1/phone/profile/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(PublicGetPhoneResponse.class);
  }

  /**
   * Removes a phone and its SIP password. It can't be undone.
   *
   * @throws io.ubik.NotFoundException when the phone doesn't exist in this organization
   * @throws io.ubik.PermissionDeniedException when the key lacks "Phones: Read / Write"
   * @throws UBIKException for any other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("DELETE", "/api/v1/phone/profile/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .query("org_id", orgId))
        .check();
  }

  private Page<PublicGetPhoneResponse> listPage(ListPhoneRequest request, int page) {
    String orgId = transport.getOrgId();
    PublicListPhoneResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/phone/profile/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(PublicListPhoneResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
