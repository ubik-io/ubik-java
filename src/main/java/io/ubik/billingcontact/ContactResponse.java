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

package io.ubik.billingcontact;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** Your organization's billing contacts, and who made the last change. */
public final class ContactResponse {

  @SerializedName("org_id")
  private String orgId;
  @SerializedName("contact_list")
  private List<Contact> contactList;
  @SerializedName("source")
  private String source;
  @SerializedName("updated_by")
  private String updatedBy;
  @SerializedName("updated_timestamp_milli")
  private long updatedTimestampMilli;

  private ContactResponse() {}

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The billing contacts, in their saved order. Empty only when the list was never set (source UNSPECIFIED).
   */
  public List<Contact> getContactList() {
    return contactList == null ? Collections.emptyList() : Collections.unmodifiableList(contactList);
  }

  /**
   * Who made the last change.
   *
   * <p>Source.UNRECOGNIZED for a value this library doesn't know; getSourceValue() gives it.
   */
  public Source getSource() {
    return Source.fromValue(source);
  }

  /** The source as the API sent it. */
  public String getSourceValue() {
    return source;
  }

  /**
   * Who made the last change: a person's email; an API key's id when an API key made it; with STAFF, a UBIK employee's email, or an id when UBIK's systems made the change. Empty when source is SEEDED or UNSPECIFIED.
   */
  public String getUpdatedBy() {
    return updatedBy;
  }

  /**
   * When the last change was made, in milliseconds since 1970-01-01 UTC; 0 when the list was never set.
   */
  public long getUpdatedTimestampMilli() {
    return updatedTimestampMilli;
  }
}
