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
package io.ubik.loginaccount;

import com.google.gson.annotations.SerializedName;

/** A group a login account is a member of. */
public final class UserGroup {

  @SerializedName("id")
  private String id;
  @SerializedName("name")
  private String name;
  @SerializedName("can_create")
  private boolean canCreate;
  @SerializedName("billing_identity_id")
  private String billingIdentityId;

  private UserGroup() {}

  /**
   * The group's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The group's name.
   */
  public String getName() {
    return name;
  }

  /**
   * true when the group's members can create for it (a user, a phone, an extension and so on). What they create belongs to the group.
   */
  public boolean getCanCreate() {
    return canCreate;
  }

  /**
   * The id of the group's billing identity; "" when none.
   */
  public String getBillingIdentityId() {
    return billingIdentityId;
  }
}
