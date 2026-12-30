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

package io.ubik.contact;

import com.google.gson.annotations.SerializedName;

/** A change to a contact, as {@link Contacts#subscribe} sends it: its id, never the contact. Read it
 * again with {@link Contacts#get}, where a {@link io.ubik.NotFoundException} means it was removed. */
public final class ChangeNotice {

  @SerializedName("resource_type")
  private String resourceType;
  @SerializedName("action")
  private String action;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("id")
  private String id;
  @SerializedName("seq")
  private long seq;

  private ChangeNotice() {}

  /**
   * What changed: CONTACT on this websocket.
   *
   * <p>ChangeNoticeResourceType.UNRECOGNIZED for a value this library doesn't know; getResourceTypeValue() gives it.
   */
  public ChangeNoticeResourceType getResourceType() {
    return ChangeNoticeResourceType.fromValue(resourceType);
  }

  /** The resourceType as the API sent it. */
  public String getResourceTypeValue() {
    return resourceType;
  }

  /**
   * How it changed.
   *
   * <p>Action.UNRECOGNIZED for a value this library doesn't know; getActionValue() gives it.
   */
  public Action getAction() {
    return Action.fromValue(action);
  }

  /** The action as the API sent it. */
  public String getActionValue() {
    return action;
  }

  /**
   * The contact's organization.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The id of what changed.
   */
  public String getId() {
    return id;
  }

  /**
   * The list's change number after this change: one more than the change before it.
   */
  public long getSeq() {
    return seq;
  }
}
