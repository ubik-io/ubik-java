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

import com.google.gson.annotations.SerializedName;

/** A billing identity, one of the businesses of an organization. */
public final class BillingIdentity {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("name")
  private String name;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private BillingIdentity() {}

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
   * Its name, unique in your organization.
   */
  public String getName() {
    return name;
  }

  /**
   * When the billing identity was created, in milliseconds since 1970-01-01 UTC.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
