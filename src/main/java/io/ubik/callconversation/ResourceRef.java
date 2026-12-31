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

package io.ubik.callconversation;

import com.google.gson.annotations.SerializedName;

/**
 * A user, phone, extension or IVR a call's step names. The view of its own type is filled; the
 * others are null, and so is its own when it can't be read with your rights (deleted, no
 * access).
 */
public final class ResourceRef {

  @SerializedName("resource_type")
  private String resourceType;
  @SerializedName("resource_id")
  private String resourceId;
  @SerializedName("extension")
  private ExtensionView extension;
  @SerializedName("phone")
  private PhoneView phone;
  @SerializedName("user")
  private UserView user;
  @SerializedName("ivr")
  private IvrView ivr;

  private ResourceRef() {}

  /**
   * What it is.
   *
   * <p>ResourceType.UNRECOGNIZED for a value this library doesn't know; getResourceTypeValue() gives it.
   */
  public ResourceType getResourceType() {
    return ResourceType.fromValue(resourceType);
  }

  /** The resourceType as the API sent it. */
  public String getResourceTypeValue() {
    return resourceType;
  }

  /**
   * Its id.
   */
  public String getResourceId() {
    return resourceId;
  }

  /**
   * The extension; null unless resource_type is EXTENSION and it can be read.
   */
  public ExtensionView getExtension() {
    return extension;
  }

  /**
   * The phone; null unless resource_type is PHONE and it can be read.
   */
  public PhoneView getPhone() {
    return phone;
  }

  /**
   * The user; null unless resource_type is USER and it can be read.
   */
  public UserView getUser() {
    return user;
  }

  /**
   * The IVR (virtual receptionist); null unless resource_type is IVR and it can be read.
   */
  public IvrView getIvr() {
    return ivr;
  }
}
