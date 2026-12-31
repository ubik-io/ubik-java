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

/** A member of a group: a login account of your organization. */
public final class GroupMember {

  @SerializedName("email")
  private String email;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("picture_url")
  private String pictureUrl;

  private GroupMember() {}

  /**
   * The member's email, which identifies them.
   */
  public String getEmail() {
    return email;
  }

  /**
   * The member's name.
   */
  public String getFullname() {
    return fullname;
  }

  /**
   * The address of the member's picture; "" when none.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }
}
