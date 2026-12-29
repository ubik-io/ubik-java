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

import com.google.gson.annotations.SerializedName;
import io.ubik.org.Address;

/** A phone number of your organization. */
public final class GetPhoneNumberResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("phone_number_e164")
  private String phoneNumberE164;
  @SerializedName("description")
  private String description;
  @SerializedName("type")
  private String type;
  @SerializedName("status")
  private String status;
  @SerializedName("incoming_calls_open")
  private PublicIncomingCalls incomingCallsOpen;
  @SerializedName("incoming_calls_closed")
  private PublicIncomingCalls incomingCallsClosed;
  @SerializedName("business_hours")
  private Schedule businessHours;
  @SerializedName("holidays")
  private PublicHolidays holidays;
  @SerializedName("general_settings")
  private GeneralSettings generalSettings;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("order_id")
  private String orderId;
  @SerializedName("emergency_address")
  private Address emergencyAddress;
  @SerializedName("fax_settings")
  private FaxSettings faxSettings;
  @SerializedName("billing_identity")
  private GetPhoneNumberResponseBillingIdentity billingIdentity;

  private GetPhoneNumberResponse() {}

  /**
   * The phone number's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The number, in E.164 format (+15145550123).
   */
  public String getPhoneNumberE164() {
    return phoneNumberE164;
  }

  /**
   * The phone number's description.
   */
  public String getDescription() {
    return description;
  }

  /**
   * VOICE or FAX.
   *
   * <p>PhoneNumberType.UNRECOGNIZED for a value this library doesn't know; getTypeValue() gives it.
   */
  public PhoneNumberType getType() {
    return PhoneNumberType.fromValue(type);
  }

  /** The type as the API sent it. */
  public String getTypeValue() {
    return type;
  }

  /**
   * PENDING_ACTIVATION or ACTIVE.
   *
   * <p>PhoneNumberStatus.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public PhoneNumberStatus getStatus() {
    return PhoneNumberStatus.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }

  /**
   * Where a call goes during business hours.
   */
  public PublicIncomingCalls getIncomingCallsOpen() {
    return incomingCallsOpen;
  }

  /**
   * Where a call goes outside business hours.
   */
  public PublicIncomingCalls getIncomingCallsClosed() {
    return incomingCallsClosed;
  }

  /**
   * The business hours, per weekday, in the general settings' time zone.
   */
  public Schedule getBusinessHours() {
    return businessHours;
  }

  /**
   * The holidays.
   */
  public PublicHolidays getHolidays() {
    return holidays;
  }

  /**
   * The time zone and the language.
   */
  public GeneralSettings getGeneralSettings() {
    return generalSettings;
  }

  /**
   * When the phone number was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The id of the order the phone number came with.
   */
  public String getOrderId() {
    return orderId;
  }

  /**
   * The emergency address, registered for 9-1-1 calls.
   */
  public Address getEmergencyAddress() {
    return emergencyAddress;
  }

  /**
   * Who gets an email when a fax arrives; empty on a VOICE number.
   */
  public FaxSettings getFaxSettings() {
    return faxSettings;
  }

  /**
   * The billing identity the phone number's costs go to; null when they aren't categorized.
   */
  public GetPhoneNumberResponseBillingIdentity getBillingIdentity() {
    return billingIdentity;
  }
}
