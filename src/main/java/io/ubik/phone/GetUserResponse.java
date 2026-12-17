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

/** A user of your organization: a person, with the sign-in account they may have. */
public final class GetUserResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("language")
  private String language;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("auth_user")
  private GetUserResponseAuthUser authUser;
  @SerializedName("call_recording_enabled")
  private boolean callRecordingEnabled;

  private GetUserResponse() {}

  /**
   * The user's id.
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
   * The user's full name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The user's language, such as fr or en.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * When the user was added, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The user's sign-in account; null when the user has none.
   */
  public GetUserResponseAuthUser getAuthUser() {
    return authUser;
  }

  /**
   * Whether the user has the call recording add-on.
   */
  public boolean getCallRecordingEnabled() {
    return callRecordingEnabled;
  }
}
