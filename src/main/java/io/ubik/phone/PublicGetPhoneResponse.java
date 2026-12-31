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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;
import io.ubik.org.Address;
import java.util.Collections;
import java.util.List;

/** A phone of your organization. */
public final class PublicGetPhoneResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("type")
  private String type;
  @SerializedName("description")
  private String description;
  @SerializedName("music_on_hold_class")
  private GetMohClassResponse musicOnHoldClass;
  @SerializedName("user_id")
  private String userId;
  @SerializedName("internal_caller_id")
  private ApiCallerId internalCallerId;
  @SerializedName("external_caller_id")
  private ApiCallerId externalCallerId;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("user")
  private GetUserResponse user;
  @SerializedName("registration_list")
  private List<PublicRegistration> registrationList;
  @SerializedName("address")
  private Address address;
  @SerializedName("call_recording_settings")
  private CallRecordingSettings callRecordingSettings;
  @SerializedName("announcement_settings")
  private AnnouncementSettings announcementSettings;
  @SerializedName("owner_list")
  private List<Owner> ownerList;
  @SerializedName("owner_auth_group_list")
  private List<OwnerAuthGroup> ownerAuthGroupList;

  private PublicGetPhoneResponse() {}

  /**
   * The phone's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The phone's type: SIP.
   */
  public String getType() {
    return type;
  }

  /**
   * The phone's description.
   */
  public String getDescription() {
    return description;
  }

  /**
   * The music on hold the phone's held callers hear.
   */
  public GetMohClassResponse getMusicOnHoldClass() {
    return musicOnHoldClass;
  }

  /**
   * The id of the phone's user; "" when the phone has none.
   */
  public String getUserId() {
    return userId;
  }

  /**
   * The caller ID the phone shows to your organization's phones.
   */
  public ApiCallerId getInternalCallerId() {
    return internalCallerId;
  }

  /**
   * The caller ID the phone shows outside your organization.
   */
  public ApiCallerId getExternalCallerId() {
    return externalCallerId;
  }

  /**
   * When the phone was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The phone's user; null when the phone has none, or the user isn't found.
   */
  public GetUserResponse getUser() {
    return user;
  }

  /**
   * Where the phone is registered: the devices signed in as this phone.
   */
  public List<PublicRegistration> getRegistrationList() {
    return registrationList == null ? Collections.emptyList() : Collections.unmodifiableList(registrationList);
  }

  /**
   * The phone's address, used to locate a 9-1-1 call from it; null when it has none.
   */
  public Address getAddress() {
    return address;
  }

  /**
   * Whether the phone's calls are recorded automatically.
   */
  public CallRecordingSettings getCallRecordingSettings() {
    return callRecordingSettings;
  }

  /**
   * What the person called hears when the recording of one of the phone's outgoing calls starts.
   */
  public AnnouncementSettings getAnnouncementSettings() {
    return announcementSettings;
  }

  /**
   * The people who own the phone: they may change it without the right "Phones: Read / Write". Empty when none, and always for a phone inside an extension's answer.
   */
  public List<Owner> getOwnerList() {
    return ownerList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerList);
  }

  /**
   * The groups that own the phone: their members may change it without the right "Phones: Read / Write". Empty when none, and always for a phone inside an extension's answer.
   */
  public List<OwnerAuthGroup> getOwnerAuthGroupList() {
    return ownerAuthGroupList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupList);
  }
}
