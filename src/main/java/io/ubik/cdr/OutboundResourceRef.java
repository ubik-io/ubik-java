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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;

/**
 * The user or the phone that placed the calls of a row.
 */
public final class OutboundResourceRef {

  @SerializedName("resource_type")
  private String resourceType;
  @SerializedName("resource_id")
  private String resourceId;
  @SerializedName("label_snapshot")
  private String labelSnapshot;
  @SerializedName("deleted")
  private boolean deleted;
  @SerializedName("phone")
  private PhoneView phone;
  @SerializedName("user")
  private UserView user;

  private OutboundResourceRef() {}

  /**
   * Whether it is a user or a phone.
   * <ul>
   *   <li>USER: a user, in user_total_list.
   *   <li>PHONE: a phone, in phone_total_list.
   * </ul>
   * <p>OutboundResourceType.UNRECOGNIZED for a value this library doesn't know;
   * getResourceTypeValue() gives it.
   */
  public OutboundResourceType getResourceType() {
    return OutboundResourceType.fromValue(resourceType);
  }

  /** The resource type as the API sent it. */
  public String getResourceTypeValue() {
    return resourceType;
  }

  /**
   * The user's or the phone's id.
   */
  public String getResourceId() {
    return resourceId;
  }

  /**
   * Its name at its latest call in the period.
   */
  public String getLabelSnapshot() {
    return labelSnapshot;
  }

  /**
   * True when the user or the phone no longer exists: user and phone are then null. False when it
   * couldn't be looked up.
   */
  public boolean getDeleted() {
    return deleted;
  }

  /**
   * The phone as it is now, with its user, when resource_type is PHONE. null for a USER, when the
   * phone no longer exists, or when it couldn't be looked up.
   */
  public PhoneView getPhone() {
    return phone;
  }

  /**
   * The user as it is now, when resource_type is USER. null for a PHONE, when the user no longer
   * exists, or when it couldn't be looked up.
   */
  public UserView getUser() {
    return user;
  }
}
