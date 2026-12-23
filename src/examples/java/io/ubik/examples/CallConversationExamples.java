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
package io.ubik.examples;

import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIK;
import io.ubik.callconversation.CallConversation;
import io.ubik.callconversation.ChangeNotice;
import io.ubik.callconversation.Invitation;
import io.ubik.callconversation.Message;
import io.ubik.callconversation.MessageList;
import io.ubik.callconversation.MessageType;

/** The conversations of the organization's calls, for the reference pages. */
public final class CallConversationExamples {

  private CallConversationExamples() {}

  public static CallConversation get(UBIK client, String callConversationId) {
    // [START call-conversation-get]
    // The id comes from a call: CdrItem.getCallConversationId(), empty when the call has none.
    CallConversation conversation = client.callConversations().get(callConversationId);
    for (Invitation invitation : conversation.getInvitationList()) {
      if (invitation.getUser() != null) { // null once the user left the organization
        System.out.println("invited: " + invitation.getUser().getFullname());
      }
    }
    // [END call-conversation-get]
    return conversation;
  }

  public static void messages(UBIK client, String callConversationId) {
    // [START call-conversation-messages]
    // Newest first, 50 per page: the pages are fetched as you go, and the loop stops after the
    // last one (its next cursor is empty).
    for (Message message : client.callConversations().listMessages(callConversationId).iterateAll()) {
      if (message.getMessageType() == MessageType.MARKDOWN) {
        System.out.println(message.getAuthor().getFullname() + ": " + message.getPayload().get("markdown"));
      } else {
        System.out.println(message.getMessageTypeValue()); // a step, a voicemail, a recording
      }
    }
    // [END call-conversation-messages]
  }

  public static Subscription subscribe(UBIK client, String callConversationId) {
    // [START call-conversation-subscribe]
    // A notice names the conversation, never the message: list its newest messages again.
    // Close the subscription when done.
    Subscription subscription = client.callConversations().subscribe(callConversationId,
        new SubscriptionListener<ChangeNotice>() {
          @Override
          public void onUpdate(ChangeNotice notice) {
            MessageList newest = client.callConversations().listMessages(notice.getId());
            System.out.println("messages: " + newest.getMessages().size());
          }

          @Override
          public void onReconnect() {
            // Notices may have been lost while it was down: list the messages again.
          }
        });
    // [END call-conversation-subscribe]
    return subscription;
  }
}
