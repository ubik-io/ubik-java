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
import java.util.Collections;
import java.util.List;

/** An organization contact, which every member sees. */
public final class Contact {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("company_name")
  private String companyName;
  @SerializedName("phone_number_list")
  private List<PhoneNumber> phoneNumberList;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private Contact() {}

  /**
   * The contact's id.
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
   * The person's full name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The person's company; empty when not given.
   */
  public String getCompanyName() {
    return companyName;
  }

  /**
   * Its 1 to 10 phone numbers.
   */
  public List<PhoneNumber> getPhoneNumberList() {
    return phoneNumberList == null ? Collections.emptyList() : Collections.unmodifiableList(phoneNumberList);
  }

  /**
   * When the contact was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
