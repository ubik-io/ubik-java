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

/** The change number of one list, as {@link ContactListener#onSeq} gets it. */
public final class ListSeq {

  @SerializedName("resource_type")
  private String resourceType;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("seq")
  private long seq;

  private ListSeq() {}

  /**
   * What the list holds: CONTACT on this websocket.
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
   * The contacts' organization.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The list's change number, as {@link ContactPage#getSeq} gives it.
   */
  public long getSeq() {
    return seq;
  }
}
