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
import io.ubik.org.Address;
import io.ubik.phonenumber.GetPhoneNumberResponse;
import io.ubik.phonenumber.IncomingCallsUpdate;
import io.ubik.phonenumber.ListPhoneNumberRequest;
import io.ubik.phonenumber.PhoneNumberStatus;
import io.ubik.phonenumber.PublicListPhoneNumberResponse;
import io.ubik.phonenumber.ScheduleUpdate;
import io.ubik.phonenumber.TimeInterval;
import io.ubik.phonenumber.UpdatePhoneNumberRequest;
import io.ubik.phonenumber.ValidateEmergencyAddressRequest;
import io.ubik.phonenumber.ValidateEmergencyAddressResponse;

/** The phone numbers, for the reference pages. */
public final class PhoneNumberExamples {

  private PhoneNumberExamples() {}

  public static PublicListPhoneNumberResponse search(UBIK client) {
    // [START phone-number-search]
    PublicListPhoneNumberResponse found = client.phoneNumbers().search("514");
    for (GetPhoneNumberResponse number : found.getData()) {
      System.out.println(number.getPhoneNumberE164() + " " + number.getStatus());
    }
    // [END phone-number-search]
    return found;
  }

  public static void list(UBIK client) {
    // [START phone-number-list]
    // The active phone numbers; the pages are fetched as you go.
    ListPhoneNumberRequest active = ListPhoneNumberRequest.newBuilder()
        .setStatus(Operator.EQUAL, PhoneNumberStatus.ACTIVE)
        .build();
    for (GetPhoneNumberResponse number : client.phoneNumbers().list(active).iterateAll()) {
      System.out.println(number.getPhoneNumberE164() + " " + number.getDescription());
    }
    // [END phone-number-list]
  }

  public static GetPhoneNumberResponse get(UBIK client, String phoneNumberId) {
    // [START phone-number-get]
    GetPhoneNumberResponse number = client.phoneNumbers().get(phoneNumberId);
    System.out.println(number.getPhoneNumberE164() + ": " + number.getIncomingCallsOpen().getDestinationType());
    // [END phone-number-get]
    return number;
  }

  public static GetPhoneNumberResponse update(
      UBIK client, String phoneNumberId, String extensionId, String ivrId) {
    // [START phone-number-update]
    // Only the parts set change: open hours to an extension, closed hours to a virtual receptionist.
    GetPhoneNumberResponse number = client.phoneNumbers().update(phoneNumberId,
        UpdatePhoneNumberRequest.newBuilder()
            .setIncomingCallsOpen(IncomingCallsUpdate.extension(extensionId))
            .setIncomingCallsClosed(IncomingCallsUpdate.ivr(ivrId))
            .setBusinessHours(ScheduleUpdate.newBuilder()
                .setMonday(TimeInterval.of(9, 0, 17, 0))
                .build())
            .build());
    // [END phone-number-update]
    return number;
  }

  public static void remove(UBIK client, String phoneNumberId) {
    // [START phone-number-remove]
    client.phoneNumbers().remove(phoneNumberId); // can't be undone
    // [END phone-number-remove]
  }

  public static ValidateEmergencyAddressResponse checkEmergencyAddress(UBIK client) {
    // [START phone-number-check-emergency-address]
    Address address = Address.newBuilder()
        .setLine1("1 Example Street").setCity("Montreal").setZoneCode("QC")
        .setPostalCode("H2X 1Y4").setCountryCode("CA")
        .build();
    ValidateEmergencyAddressResponse answer = client.phoneNumbers().checkEmergencyAddress(
        ValidateEmergencyAddressRequest.newBuilder(address).build());
    // A refused address is an answer, not an error.
    System.out.println(answer.getValid() ? "valid" : answer.getMessage());
    // [END phone-number-check-emergency-address]
    return answer;
  }
}
