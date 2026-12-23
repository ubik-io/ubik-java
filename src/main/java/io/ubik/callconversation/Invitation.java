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
 * An invitation to the conversation.
 */
public final class Invitation {

  @SerializedName("user")
  private User user;
  @SerializedName("invited_by_user")
  private User invitedByUser;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private Invitation() {}

  /**
   * The invited user; null when the user can no longer be read (left the organization).
   */
  public User getUser() {
    return user;
  }

  /**
   * The user who invited them; null when that user can no longer be read.
   */
  public User getInvitedByUser() {
    return invitedByUser;
  }

  /**
   * When the invitation was made, in milliseconds since 1970 (UTC).
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
