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
import java.util.Map;

/**
 * A message of the conversation.
 */
public final class Message {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("thread_id")
  private String threadId;
  @SerializedName("creation_timestamp_nano")
  private long creationTimestampNano;
  @SerializedName("author")
  private Author author;
  @SerializedName("message_type")
  private String messageType;
  @SerializedName("payload")
  private Map<String, Object> payload;
  @SerializedName("sequence_id")
  private long sequenceId;
  @SerializedName("reactions")
  private List<Reaction> reactions;
  @SerializedName("mention_user_list")
  private List<Author> mentionUserList;
  @SerializedName("in_reply_to")
  private MessageReply inReplyTo;
  @SerializedName("updated_by_user")
  private User updatedByUser;
  @SerializedName("cdr_id")
  private String cdrId;
  @SerializedName("resource_list")
  private List<ResourceRef> resourceList;

  private Message() {}

  /**
   * The message's id.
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
   * The id of the conversation's message thread, the same for every message of the
   * conversation.
   */
  public String getThreadId() {
    return threadId;
  }

  /**
   * When the message was added, in nanoseconds since 1970 (UTC).
   */
  public long getCreationTimestampNano() {
    return creationTimestampNano;
  }

  /**
   * Who wrote it; an empty email for UBIK (a step of the call, a voicemail, a recording).
   */
  public Author getAuthor() {
    return author;
  }

  /**
   * What the message is.
   *
   * <p>MessageType.UNRECOGNIZED for a value this library doesn't know; getMessageTypeValue() gives it.
   */
  public MessageType getMessageType() {
    return MessageType.fromValue(messageType);
  }

  /** The messageType as the API sent it. */
  public String getMessageTypeValue() {
    return messageType;
  }

  /**
   * The message's content, by message type. The keys the API names:
   *
   * <ul>
   *   <li>MARKDOWN: {@code markdown}, the text a person wrote; other keys may be there.
   *   <li>VOICEMAIL, VOICEMAIL_TRANSCRIPTION and VOICEMAIL_UPDATE: {@code message_id}, the
   *       voicemail's id.
   *   <li>CALL_RECORDING: {@code recording_session_id}; play it with {@link #getCdrId()}.
   *   <li>Every message UBIK writes: {@code message_key}; show one message per key. A person's
   *       message has none.
   * </ul>
   *
   * <p>A step of the call (CALL_EVENT) carries more fields, which the API doesn't describe and
   * can change. Values are JSON values: String, Long or Double, Boolean, List, Map. A time in
   * the payload can be rounded: order and tell messages apart by sequence id or id. Empty when
   * absent.
   */
  public Map<String, Object> getPayload() {
    return payload == null ? Collections.emptyMap() : Collections.unmodifiableMap(payload);
  }

  /**
   * The message's rank in the conversation, by arrival, from 1.
   */
  public long getSequenceId() {
    return sequenceId;
  }

  /**
   * The reactions to the message, one per emoji.
   */
  public List<Reaction> getReactions() {
    return reactions == null ? Collections.emptyList() : Collections.unmodifiableList(reactions);
  }

  /**
   * The people the message names.
   */
  public List<Author> getMentionUserList() {
    return mentionUserList == null ? Collections.emptyList() : Collections.unmodifiableList(mentionUserList);
  }

  /**
   * The message this one answers; null when it answers none.
   */
  public MessageReply getInReplyTo() {
    return inReplyTo;
  }

  /**
   * For VOICEMAIL_UPDATE, the user who archived or unarchived the voicemail; null
   * otherwise.
   */
  public User getUpdatedByUser() {
    return updatedByUser;
  }

  /**
   * For CALL_RECORDING, the call's id in the call history, to play the recording; null for
   * other messages, or when the call history has no call of this conversation that you may see.
   */
  public String getCdrId() {
    return cdrId;
  }

  /**
   * For CALL_EVENT, the users, phones, extensions and IVRs the step names, with their names and
   * pictures as they are now; empty for other messages.
   */
  public List<ResourceRef> getResourceList() {
    return resourceList == null ? Collections.emptyList() : Collections.unmodifiableList(resourceList);
  }
}
