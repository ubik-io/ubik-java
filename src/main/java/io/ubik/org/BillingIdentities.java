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
package io.ubik.org;

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * Your organization's billing identities. An organization made of several
 * businesses has one per business: its invoice is split between them. Get it
 * with {@code client.billingIdentities()}.
 *
 * <p>Reading them needs no right: every API key can. Only an administrator
 * adds, renames or removes one, in UBIK.
 */
public final class BillingIdentities {

  private final Transport transport;

  /** Internal: get this service with {@code client.billingIdentities()}. */
  public BillingIdentities(Transport transport) {
    this.transport = transport;
  }

  /**
   * Lists every billing identity, by name.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<BillingIdentity> list() {
    return list(ListBillingIdentityRequest.newBuilder().build());
  }

  /**
   * Lists the billing identities that match the request.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<BillingIdentity> list(ListBillingIdentityRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * Gets one billing identity.
   *
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when it doesn't exist in the organization
   * @throws UBIKException for any other refusal or a network error
   */
  public BillingIdentity get(String id) {
    return transport
        .send(ApiRequest.of("GET", path() + "/" + ApiRequest.segment(id, "id"), readScope()))
        .check()
        .parse(BillingIdentity.class);
  }

  private Page<BillingIdentity> listPage(ListBillingIdentityRequest request, int page) {
    ListBillingIdentityResponse body =
        transport
            .send(ApiRequest.of("POST", path() + "/list", readScope()).json(request.toJson(page)))
            .check()
            .parse(ListBillingIdentityResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }

  private String path() {
    return "/api/v1/org/" + ApiRequest.segment(transport.getOrgId(), "orgId") + "/billing-identity";
  }

  private String readScope() {
    return "login:" + transport.getOrgId() + ":rw";
  }
}
