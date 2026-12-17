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

/** The phone number a call goes to. */
public final class IncomingCallsPhoneNumber {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("phone_number_e164")
  private String phoneNumberE164;
  @SerializedName("status")
  private String status;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private IncomingCallsPhoneNumber() {}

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
   * The number, in E.164 format.
   */
  public String getPhoneNumberE164() {
    return phoneNumberE164;
  }

  /**
   * PENDING_ACTIVATION or ACTIVE.
   */
  public String getStatus() {
    return status;
  }

  /**
   * When the phone number was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
