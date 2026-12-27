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
 * A person who wrote, reacted, was named or read. An empty email means a message written by
 * UBIK (a step of the call, a voicemail, a recording), with fullname "UBIK".
 */
public final class Author {

  @SerializedName("email")
  private String email;
  @SerializedName("fullname")
  private String fullname;
  @SerializedName("picture_url")
  private String pictureUrl;

  private Author() {}

  /**
   * The person's login email; empty for UBIK.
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
   * The link to the person's picture; empty when there is none.
   */
  public String getPictureUrl() {
    return pictureUrl;
  }
}
