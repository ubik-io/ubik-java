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

/** One of the businesses your organization splits its costs between. */
public final class GetPhoneNumberResponseBillingIdentity {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("name")
  private String name;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private GetPhoneNumberResponseBillingIdentity() {}

  /**
   * The billing identity's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The billing identity's name.
   */
  public String getName() {
    return name;
  }

  /**
   * When the billing identity was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
