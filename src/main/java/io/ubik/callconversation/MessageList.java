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
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Function;

/**
 * One page of a conversation's messages, newest first, up to 50, and how far each reader has
 * read. A page leads only to older messages: for messages added since, call
 * {@link CallConversations#listMessages(String)} again, or follow the conversation with
 * {@link CallConversations#subscribe}.
 */
public final class MessageList {

  @SerializedName("messages")
  private List<Message> messages;
  @SerializedName("next_cursor")
  private String nextCursor;
  @SerializedName("read_status_list")
  private List<ReadStatus> readStatusList;

  private transient Function<String, MessageList> loader;

  private MessageList() {}

  /** Internal: lets {@link #getNextPage()} request the next page. */
  MessageList withLoader(Function<String, MessageList> loader) {
    this.loader = loader;
    return this;
  }

  /**
   * The page's messages, newest first. The order is the change's: a call's step can arrive late
   * and take its place among older messages.
   */
  public List<Message> getMessages() {
    return messages == null ? Collections.emptyList() : Collections.unmodifiableList(messages);
  }

  /**
   * The cursor of the next, older page; empty on the last page. Pass it to
   * {@link CallConversations#listMessages(String, String)} to go on later: a cursor doesn't expire.
   */
  public String getNextCursor() {
    return nextCursor == null ? "" : nextCursor;
  }

  /** How far each reader has read: the whole conversation's, the same on every page. */
  public List<ReadStatus> getReadStatusList() {
    return readStatusList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(readStatusList);
  }

  /** True when an older page follows this one. */
  public boolean hasNextPage() {
    return !getNextCursor().isEmpty();
  }

  /**
   * The next, older page, from a new request; null when this is the last one.
   *
   * @throws io.ubik.UBIKException for any refusal or a network error
   */
  public MessageList getNextPage() {
    return hasNextPage() ? loader.apply(getNextCursor()) : null;
  }

  /**
   * Every message from this page on, older and older, requesting each further page as the loop
   * reaches it. It stops after the last page.
   */
  public Iterable<Message> iterateAll() {
    return () ->
        new Iterator<Message>() {
          private MessageList current = MessageList.this;
          private Iterator<Message> items = getMessages().iterator();

          @Override
          public boolean hasNext() {
            while (!items.hasNext()) {
              if (current == null || !current.hasNextPage()) {
                return false;
              }
              current = current.getNextPage();
              items = current.getMessages().iterator();
            }
            return true;
          }

          @Override
          public Message next() {
            if (!hasNext()) {
              throw new NoSuchElementException();
            }
            return items.next();
          }
        };
  }
}
