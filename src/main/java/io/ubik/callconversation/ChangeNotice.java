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
 * A message was added to a conversation, or a reaction added or removed, as
 * {@link CallConversations#subscribe} sends it: the conversation's id, never the message. List
 * the messages again with {@link CallConversations#listMessages(String)}.
 */
public final class ChangeNotice {

  @SerializedName("resource_type")
  private String resourceType;
  @SerializedName("action")
  private String action;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("id")
  private String id;

  private ChangeNotice() {}

  /**
   * What changed: CALL_CONVERSATION on this websocket.
   *
   * <p>ChangeNoticeResourceType.UNRECOGNIZED for a value this library doesn't know; getResourceTypeValue() gives it.
   */
  public ChangeNoticeResourceType getResourceType() {
    return ChangeNoticeResourceType.fromValue(resourceType);
  }

  /** The resourceType as the API sent it. */
  public String getResourceTypeValue() {
    return resourceType;
  }

  /**
   * How it changed: always ADD, even for a removed reaction.
   *
   * <p>Action.UNRECOGNIZED for a value this library doesn't know; getActionValue() gives it.
   */
  public Action getAction() {
    return Action.fromValue(action);
  }

  /** The action as the API sent it. */
  public String getActionValue() {
    return action;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The conversation's id.
   */
  public String getId() {
    return id;
  }
}
