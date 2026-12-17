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
package io.ubik.user;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A user of your organization. */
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
  @SerializedName("last_activity_timestamp_milli")
  private long lastActivityTimestampMilli;
  @SerializedName("mfa_config_list")
  private List<MfaConfig> mfaConfigList;

  private GetUserResponse() {}

  /**
   * The user's email, which identifies them.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The user's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The language of the user's emails and screens, en or fr.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * The user's time zone, an IANA name such as America/Montreal.
   */
  public String getTimezone() {
    return timezone;
  }

  /**
   * The user's rights in this organization, as scopes (resource:org_id:action). admin:{org_id}:rw is an administrator of the organization.
   */
  public List<String> getScopeList() {
    return scopeList == null ? Collections.emptyList() : Collections.unmodifiableList(scopeList);
  }

  /**
   * The URL of the user's picture; "" when none.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }

  /**
   * When the user last signed in or refreshed a session, in Unix milliseconds; 0 if never.
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }

  /**
   * The user's sign-in factors.
   */
  public List<MfaConfig> getMfaConfigList() {
    return mfaConfigList == null ? Collections.emptyList() : Collections.unmodifiableList(mfaConfigList);
  }
}
