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
package io.ubik.phonesystemuser;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** The login account linked to a phone system user. */
public final class GetUserResponseAuthUser {

  @SerializedName("email")
  private String email;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("language")
  private String language;
  @SerializedName("scope_list")
  private List<String> scopeList;
  @SerializedName("picture_url")
  private String pictureUrl;
  @SerializedName("last_activity_timestamp_milli")
  private long lastActivityTimestampMilli;

  private GetUserResponseAuthUser() {}

  /**
   * The login account's email.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The login account's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The login account's language.
   */
  public String getLanguage() {
    return language;
  }

  /**
   * The login account's rights, as scopes.
   */
  public List<String> getScopeList() {
    return scopeList == null ? Collections.emptyList() : Collections.unmodifiableList(scopeList);
  }

  /**
   * The address of the login account's picture; empty without one.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }

  /**
   * When the login account was last active, in milliseconds since 1970-01-01 UTC.
   */
  public long getLastActivityTimestampMilli() {
    return lastActivityTimestampMilli;
  }
}
