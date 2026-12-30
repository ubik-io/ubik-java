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
import java.util.Collections;
import java.util.List;

/** A login account of your organization: what a person signs in to UBIK with. */
public final class GetUserResponse {

  @SerializedName("email")
  private String email;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("language")
  private String language;
  @SerializedName("timezone")
  private String timezone;
  @SerializedName("scope_list")
  private List<String> scopeList;
  @SerializedName("picture_url")
  private String pictureUrl;
  @SerializedName("picture_source")
  private String pictureSource;
  @SerializedName("last_activity_timestamp_milli")
  private long lastActivityTimestampMilli;
  @SerializedName("mfa_config_list")
  private List<MfaConfig> mfaConfigList;
  @SerializedName("group_list")
  private List<UserGroup> groupList;
  @SerializedName("owner_auth_group_id_list")
  private List<String> ownerAuthGroupIdList;

  private GetUserResponse() {}

  /**
   * The login account's email, which identifies it.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The person's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The language of the person's emails and screens, en or fr.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * The person's time zone, an IANA name such as America/Montreal.
   */
  public String getTimezone() {
    return timezone;
  }

  /**
   * The person's rights in this organization, as scopes (resource:org_id:action). admin:{org_id}:rw is an administrator of the organization.
   */
  public List<String> getScopeList() {
    return scopeList == null ? Collections.emptyList() : Collections.unmodifiableList(scopeList);
  }

  /**
   * The address of the person's picture, {@code https://ubik.io/api/v1/auth/picture/{id}}; "" when none. A new picture gets a new address, so an address always shows the same picture and can be kept in a cache.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }

  /**
   * Where the picture comes from: UNSPECIFIED when there is none, UPLOAD when it was uploaded in UBIK, OAUTH2_GOOGLE or OAUTH2_MICROSOFT when it comes from the Google or Microsoft account the person signs in with.
   *
   * <p>PictureSource.UNRECOGNIZED for a value this library doesn't know; getPictureSourceValue() gives it.
   */
  public PictureSource getPictureSource() {
    return PictureSource.fromValue(pictureSource);
  }

  /** The picture's source as the API sent it. */
  public String getPictureSourceValue() {
    return pictureSource;
  }

  /**
   * When the person last signed in or refreshed a session, in Unix milliseconds; 0 if never.
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }

  /**
   * The person's sign-in factors.
   */
  public List<MfaConfig> getMfaConfigList() {
    return mfaConfigList == null ? Collections.emptyList() : Collections.unmodifiableList(mfaConfigList);
  }

  /**
   * The groups of this organization the login account is a member of, by name. Empty when none.
   */
  public List<UserGroup> getGroupList() {
    return groupList == null ? Collections.emptyList() : Collections.unmodifiableList(groupList);
  }

  /**
   * The ids of the groups of this organization that own the login account. Empty when none.
   */
  public List<String> getOwnerAuthGroupIdList() {
    return ownerAuthGroupIdList == null ? Collections.emptyList() : Collections.unmodifiableList(ownerAuthGroupIdList);
  }
}
