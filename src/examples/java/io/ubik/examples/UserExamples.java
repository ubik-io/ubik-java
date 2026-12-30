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

import io.ubik.UBIK;
import io.ubik.cdr.Operator;
import io.ubik.user.GetUserResponse;
import io.ubik.user.ListUserRequest;
import io.ubik.user.ListUserResponse;

/** The users, for the reference pages. */
public final class UserExamples {

  private UserExamples() {}

  public static ListUserResponse search(UBIK client) {
    // [START user-search]
    ListUserResponse found = client.users().search("Julie");
    for (GetUserResponse user : found.getData()) {
      System.out.println(user.getId() + " " + user.getFullname());
    }
    // [END user-search]
    return found;
  }

  public static void list(UBIK client, String billingIdentityId) {
    // [START user-list]
    // The users of one billing identity, by name; the pages are fetched as you go.
    ListUserRequest ofIdentity = ListUserRequest.newBuilder()
        .setBillingIdentityId(Operator.EQUAL, billingIdentityId)
        .build();
    for (GetUserResponse user : client.users().list(ofIdentity).iterateAll()) {
      System.out.println(user.getId() + " " + user.getFullname());
    }
    // [END user-list]
  }

  public static GetUserResponse get(UBIK client, String userId) {
    // [START user-get]
    GetUserResponse user = client.users().get(userId);
    // null when the user's costs aren't categorized.
    if (user.getBillingIdentity() != null) {
      System.out.println(user.getFullname() + " " + user.getBillingIdentity().getName());
    }
    // [END user-get]
    return user;
  }
}
