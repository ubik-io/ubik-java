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
package io.ubik.phonenumber;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Text;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The phone numbers of your organization. Get it with {@code
 * client.phoneNumbers()}.
 *
 * <p>Reading them and checking an emergency address need no right: every API
 * key can. Updating and removing need the right "Phone numbers: Read / Write".
 */
public final class PhoneNumbers {

  private final Transport transport;

  /** Internal: get this service with {@code client.phoneNumbers()}. */
  public PhoneNumbers(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw";
  }

  private static String writeScope(String orgId) {
    return "login:" + orgId + ":rw phone-number:" + orgId + ":rw";
  }

  /**
   * Searches the phone numbers by their digits, as typed in a search box: the
   * first 100 matches, and how many match in all. To go through every phone
   * number, use {@link #list()}.
   *
   * @param q the digits to search for; the API removes control characters, then spaces at both ends
   * @throws IllegalArgumentException before sending, when nothing is left of q once they are removed
   * @throws UBIKException for any refusal or a network error
   */
  public PublicListPhoneNumberResponse search(String q) {
    Objects.requireNonNull(q, "q");
    if (Text.isEmptyNormalized(q)) {
      throw new IllegalArgumentException("q can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/phone-number/search", readScope(orgId))
                .query("org_id", orgId)
                .query("q", q))
        .check()
        .parse(PublicListPhoneNumberResponse.class);
  }

  /**
   * The first page of the phone numbers, by number ascending, numbers pending
   * activation included. Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<GetPhoneNumberResponse> list() {
    return list(ListPhoneNumberRequest.newBuilder().build());
  }

  /**
   * The first page of the phone numbers the request selects, in its order.
   * Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<GetPhoneNumberResponse> list(ListPhoneNumberRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One phone number: where its calls go in and outside business hours and on
   * holidays, its business hours, time zone, language, emergency address and,
   * for a fax number, who gets the received faxes.
   *
   * @throws io.ubik.NotFoundException when the phone number doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error
   */
  public GetPhoneNumberResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/phone-number/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(GetPhoneNumberResponse.class);
  }

  /**
   * Changes the parts of a phone number the request sets; every other part
   * stays as it is.
   *
   * @return the phone number, as changed
   * @throws io.ubik.NotFoundException when the phone number doesn't exist in this organization
   *     (empty message body), when a destination doesn't (the message names the field), or when a changed emergency address is
   *     registered and the organization doesn't exist
   * @throws io.ubik.PermissionDeniedException when the key lacks "Phone numbers: Read / Write"
   * @throws UBIKException with status 400 and the reason (or the emergency service provider's
   *     message) for a part the API refuses; 503 when the emergency service provider couldn't be
   *     asked about the address, and nothing was changed; for any other refusal or a network error
   */
  public GetPhoneNumberResponse update(String id, UpdatePhoneNumberRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("PATCH", "/api/v1/phone-number/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(GetPhoneNumberResponse.class);
  }

  /**
   * Removes a phone number from your organization, with its 9-1-1
   * registration. Your other phone numbers that send calls to it hang up
   * instead, shortly after. It can't be undone.
   *
   * @throws io.ubik.NotFoundException when the phone number doesn't exist in this organization
   * @throws io.ubik.PermissionDeniedException when the key lacks "Phone numbers: Read / Write"
   * @throws UBIKException with status 409 when it is your organization's last phone number that is
   *     active or pending activation; for any other refusal or a network error
   */
  public void remove(String id) {
    String orgId = transport.getOrgId();
    transport
        .send(
            ApiRequest.of("DELETE", "/api/v1/phone-number/" + ApiRequest.segment(id, "id"), writeScope(orgId))
                .query("org_id", orgId))
        .check();
  }

  /**
   * Asks whether the emergency service provider would accept an address,
   * before you send it. Nothing is stored. A refused address is an answer,
   * not an error: {@link ValidateEmergencyAddressResponse#getValid()} false,
   * with the provider's message and, when it offers one, a suggestion.
   *
   * @throws UBIKException with status 400 for an incomplete or invalid address, or one outside
   *     Canada (outside Canada and the United States with jurisdiction CA); 503 when the emergency
   *     service provider couldn't be asked; for any other refusal or a network error
   */
  public ValidateEmergencyAddressResponse checkEmergencyAddress(ValidateEmergencyAddressRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("POST", "/api/v1/phone-number/emergency-address/validate", readScope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(ValidateEmergencyAddressResponse.class);
  }

  private Page<GetPhoneNumberResponse> listPage(ListPhoneNumberRequest request, int page) {
    String orgId = transport.getOrgId();
    PublicListPhoneNumberResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/phone-number/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(PublicListPhoneNumberResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
