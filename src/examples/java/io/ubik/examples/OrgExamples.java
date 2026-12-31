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

package io.ubik.examples;

import io.ubik.Page;
import io.ubik.UBIK;
import io.ubik.org.BillingIdentity;
import io.ubik.org.GetOrgResponse;

/** The organization, for the reference pages. */
public final class OrgExamples {

  private OrgExamples() {}

  public static GetOrgResponse get(UBIK client) {
    // [START org-get]
    // The organization of the client's API key.
    GetOrgResponse org = client.org().get();
    System.out.println(org.getName() + " " + org.getActivation());
    // [END org-get]
    return org;
  }

  public static Page<BillingIdentity> listBillingIdentities(UBIK client) {
    // [START billing-identity-list]
    // Every billing identity, by name.
    Page<BillingIdentity> identities = client.billingIdentities().list();
    for (BillingIdentity identity : identities.iterateAll()) {
      System.out.println(identity.getId() + " " + identity.getName());
    }
    // [END billing-identity-list]
    return identities;
  }

  public static BillingIdentity getBillingIdentity(UBIK client, String billingIdentityId) {
    // [START billing-identity-get]
    BillingIdentity identity = client.billingIdentities().get(billingIdentityId);
    System.out.println(identity.getName());
    // [END billing-identity-get]
    return identity;
  }
}
