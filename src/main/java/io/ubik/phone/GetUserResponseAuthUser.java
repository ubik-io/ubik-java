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

/** A user's sign-in account. */
public final class GetUserResponseAuthUser {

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

  private GetUserResponseAuthUser() {}

  /**
   * The account's email.
   */
  public String getEmail() {
    return email;
  }

  /**
   * An organization id, or "".
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The account's full name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The URL of the account's picture; "" when it has none.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }

  /**
   * Whether the account is confirmed.
   */
  public boolean getIsConfirmed() {
    return isConfirmed;
  }

  /**
   * The account's last activity, in Unix milliseconds; 0 for none.
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }
}
