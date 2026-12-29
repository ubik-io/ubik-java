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
package io.ubik.phonesystemuser;

import com.google.gson.annotations.SerializedName;

/** The billing identity a phone system user's costs go to. */
public final class GetUserResponseBillingIdentity {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("name")
  private String name;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private GetUserResponseBillingIdentity() {}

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
   * When the billing identity was added, in milliseconds since 1970-01-01 UTC.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
