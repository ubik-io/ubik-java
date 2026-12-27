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
 * A user's login.
 */
public final class AuthUser {

  @SerializedName("email")
  private String email;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("picture_url")
  private String pictureUrl;
  @SerializedName("is_confirmed")
  private boolean isConfirmed;
  @SerializedName("last_activity_timestamp_milli")
  private long lastActivityTimestampMilli;

  private AuthUser() {}

  /**
   * The login's email.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The login's organization.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The login's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The link to the login's picture; empty when there is none.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }

  /**
   * Whether the login's email is confirmed.
   */
  public boolean getIsConfirmed() {
    return isConfirmed;
  }

  /**
   * The login's last activity, in milliseconds since 1970 (UTC).
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }
}
