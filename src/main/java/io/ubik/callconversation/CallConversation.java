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
import java.util.Collections;
import java.util.List;

/**
 * A call's conversation. Before the call's first step is stored, call_id is empty,
 * creation_timestamp_milli is 0 and the invitation list is empty: ask again.
 */
public final class CallConversation {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("call_id")
  private String callId;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("invitation_list")
  private List<Invitation> invitationList;

  private CallConversation() {}

  /**
   * The conversation's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The call's id in the call history; empty before the call's first step is stored.
   */
  public String getCallId() {
    return callId;
  }

  /**
   * When the conversation was created (its first event stored), in milliseconds since 1970
   * (UTC); for a voicemail left before conversations existed, when the voicemail was left; 0
   * before the call's first step is stored.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * The people invited to the conversation, oldest first.
   */
  public List<Invitation> getInvitationList() {
    return invitationList == null ? Collections.emptyList() : Collections.unmodifiableList(invitationList);
  }
}
