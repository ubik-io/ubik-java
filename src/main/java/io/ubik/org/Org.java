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

import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.Transport;

/**
 * Your organization. Get it with {@code client.org()}.
 *
 * <p>Reading it needs no right: every API key can.
 */
public final class Org {

  private final Transport transport;

  /** Internal: get this service with {@code client.org()}. */
  public Org(Transport transport) {
    this.transport = transport;
  }

  /**
   * Gets your organization: its name, billing address and currency, where it
   * stands in its activation, whether it is suspended, and its fax add-on.
   *
   * @throws io.ubik.NotFoundException when the organization doesn't exist
   * @throws UBIKException for any other refusal or a network error
   */
  public GetOrgResponse get() {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of(
                "GET", "/api/v1/org/" + ApiRequest.segment(orgId, "orgId"), "login:" + orgId + ":rw"))
        .check()
        .parse(GetOrgResponse.class);
  }
}
