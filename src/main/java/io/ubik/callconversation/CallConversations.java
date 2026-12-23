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

import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.ReconnectingSubscription;
import io.ubik.internal.Transport;
import java.util.Objects;

/**
 * The conversations of your organization's calls: each call's steps, voicemail and recordings as
 * they happen, and the messages people write about it. Get it with
 * {@code client.callConversations()}. A conversation's id is a call's
 * {@link io.ubik.cdr.CdrItem#getCallConversationId()}.
 *
 * <p>Reading and following need the right "Call history: Read" (or organization admin). Writing
 * a message, marking messages read, reacting and inviting take the token of a person signed in
 * to a UBIK app: an API key is refused, so this library doesn't offer them.
 */
public final class CallConversations {

  private final Transport transport;

  /** Internal: get this service with {@code client.callConversations()}. */
  public CallConversations(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw cdr:" + orgId + ":r";
  }

  /**
   * A conversation and the people invited to it. Before the call's first step is stored, call_id
   * is empty, creation_timestamp_milli is 0 and the invitation list is empty: ask again.
   *
   * @throws io.ubik.NotFoundException when the conversation doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error. A key without "Call history:
   *     Read" gets no access token: the status is 400 and the message has invalid_scope
   */
  public CallConversation get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", path(id), readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(CallConversation.class);
  }

  /**
   * The first page of the messages, newest first, up to 50, and how far each reader has read.
   * Use {@link MessageList#iterateAll()} for every message. Empty before the call's first step is
   * stored.
   *
   * @throws io.ubik.NotFoundException when the conversation doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error. A key without "Call history:
   *     Read" gets no access token: the status is 400 and the message has invalid_scope
   */
  public MessageList listMessages(String id) {
    return listMessages(id, "");
  }

  /**
   * The page of messages a cursor points to, then older and older with
   * {@link MessageList#iterateAll()}.
   *
   * @param cursor the {@link MessageList#getNextCursor()} of an earlier page; empty for the first
   *     page
   * @throws io.ubik.NotFoundException when the conversation doesn't exist in this organization
   * @throws UBIKException with status 400 when the cursor isn't one this API gave; for any other
   *     refusal or a network error. A key without "Call history: Read" gets no access token: the
   *     status is 400 and the message has invalid_scope
   */
  public MessageList listMessages(String id, String cursor) {
    Objects.requireNonNull(cursor, "cursor");
    String route = path(id) + "/messages/list";
    String orgId = transport.getOrgId();
    ApiRequest request = ApiRequest.of("GET", route, readScope(orgId)).query("org_id", orgId);
    if (!cursor.isEmpty()) {
      request = request.query("cursor", cursor);
    }
    return transport
        .send(request)
        .check()
        .parse(MessageList.class)
        .withLoader(next -> listMessages(id, next));
  }

  /**
   * Follows a conversation: {@link SubscriptionListener#onUpdate} gets a {@link ChangeNotice}
   * each time a message is added, or a reaction added or removed. A notice holds the
   * conversation's id, never the message: list the messages again with
   * {@link #listMessages(String)}. It can open before the call's first step is stored.
   *
   * <p>The subscription reconnects on its own until you close it.
   * {@link SubscriptionListener#onReconnect} is called when notices may have been lost (the
   * websocket dropped): list the messages again.
   *
   * @return once the websocket is open
   * @throws io.ubik.NotFoundException when the conversation doesn't exist in this organization
   * @throws io.ubik.ConnectionException when no opening got an answer, three times
   * @throws UBIKException for any other refusal. A key without "Call history: Read" gets no access
   *     token: the status is 400 and the message has invalid_scope
   */
  public Subscription subscribe(String id, SubscriptionListener<ChangeNotice> listener) {
    Objects.requireNonNull(listener, "listener");
    String route = path(id) + "/subscribe";
    String orgId = transport.getOrgId();
    return ReconnectingSubscription.subscribe(
        transport,
        ApiRequest.of("GET", route, readScope(orgId)).query("org_id", orgId),
        route,
        ChangeNotice.class,
        listener);
  }

  private static String path(String id) {
    return "/api/v1/call-conversation/" + ApiRequest.segment(id, "id");
  }
}
