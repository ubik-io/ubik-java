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
import io.ubik.phone.AddPhoneRequest;
import io.ubik.phone.AddPhoneResponse;
import io.ubik.phone.ApiCallerId;
import io.ubik.phone.ListPhoneRequest;
import io.ubik.phone.PublicGetPhoneResponse;
import io.ubik.phone.PublicListPhoneResponse;
import io.ubik.phone.UpdatePhoneRequest;

/** The phones, for the reference pages. */
public final class PhoneExamples {

  private PhoneExamples() {}

  public static PublicListPhoneResponse search(UBIK client) {
    // [START phone-search]
    PublicListPhoneResponse found = client.phones().search("front desk");
    for (PublicGetPhoneResponse phone : found.getData()) {
      System.out.println(phone.getId() + " " + phone.getDescription());
    }
    // [END phone-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START phone-list]
    // The phones without a user; the pages are fetched as you go.
    ListPhoneRequest withoutUser = ListPhoneRequest.newBuilder()
        .setUserId(Operator.EQUAL, "")
        .build();
    for (PublicGetPhoneResponse phone : client.phones().list(withoutUser).iterateAll()) {
      System.out.println(phone.getId() + " " + phone.getDescription());
    }
    // [END phone-list]
  }

  public static PublicGetPhoneResponse get(UBIK client, String phoneId) {
    // [START phone-get]
    PublicGetPhoneResponse phone = client.phones().get(phoneId);
    System.out.println(phone.getDescription() + " " + phone.getType());
    // [END phone-get]
    return phone;
  }

  public static AddPhoneResponse add(UBIK client) {
    // [START phone-add]
    // A SIP phone; give it a user and its settings with update().
    AddPhoneResponse added = client.phones().add(AddPhoneRequest.newBuilder("Front desk").build());
    String phoneId = added.getPhone().getId();
    // [END phone-add]
    System.out.println(phoneId);
    return added;
  }

  public static PublicGetPhoneResponse update(UBIK client, String phoneId, String userId) {
    // [START phone-update]
    // Only the settings set change.
    PublicGetPhoneResponse phone = client.phones().update(phoneId,
        UpdatePhoneRequest.newBuilder()
            .setUserId(userId)
            .setInternalCallerId(ApiCallerId.of("Front desk", "201"))
            .build());
    // [END phone-update]
    return phone;
  }

  public static void remove(UBIK client, String phoneId) {
    // [START phone-remove]
    client.phones().remove(phoneId); // with its SIP password; can't be undone
    // [END phone-remove]
  }
}
