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

package io.ubik;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.ubik.examples.AudioFileExamples;
import io.ubik.examples.CallConversationExamples;
import io.ubik.examples.ContactExamples;
import io.ubik.examples.FaxExamples;
import io.ubik.examples.FileExamples;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * The reference pages' examples for the organization's contacts, faxes, files and audio files.
 * The subscriptions open their websocket on the page's route and print what the published
 * message holds.
 */
class ContactFileExamplesTest extends ReferenceExamplesTestBase {

  static final List<String> IDS =
      List.of(
          "contact-search", "contact-list", "contact-get", "contact-add", "contact-update",
          "contact-subscribe", "contact-remove", "fax-list", "fax-get", "fax-link", "file-list",
          "file-get", "file-add", "file-upload", "file-subscribe", "file-remove",
          "audio-file-convert", "audio-file-subscribe", "call-conversation-get",
          "call-conversation-messages", "call-conversation-subscribe");

  private static final long WAIT = 5000;

  @Override
  List<String> ids() {
    return IDS;
  }

  @Override
  String call(String id) {
    switch (id) {
      case "fax-link":
        return "client.faxes().getPdfLink(";
      case "audio-file-convert":
        return "client.audio().add(";
      case "audio-file-subscribe":
        return "client.audio().subscribe(";
      case "call-conversation-messages":
        return "client.callConversations().listMessages(";
      case "call-conversation-get":
        return "client.callConversations().get(";
      case "call-conversation-subscribe":
        return "client.callConversations().subscribe(";
      default:
        break;
    }
    String[][] prefixes = {{"contact-", "contacts()"}, {"fax-", "faxes()"}, {"file-", "storage()"}};
    for (String[] p : prefixes) {
      if (id.startsWith(p[0])) {
        return "client." + p[1] + "." + id.substring(p[0].length()) + "(";
      }
    }
    throw new AssertionError("no call for " + id);
  }

  @Override
  boolean mayAlsoShow(String id, String other) {
    // The contact listener reads the changed contact again.
    // The conversation listener lists the messages again.
    return (id.equals("contact-subscribe") && other.equals("contact-get"))
        || (id.equals("call-conversation-subscribe") && other.equals("call-conversation-messages"));
  }

  @Override
  java.util.Map<String, String> headers(String path) {
    // FilesTest checks the upload sends them.
    return path.equals("/api/v1/storage/upload")
        ? java.util.Map.of("FileID", "file-2", "OrgID", TestKeys.ORG_ID)
        : java.util.Map.of();
  }

  @Test
  void contacts() {
    PublicOpenAPI f = PublicOpenAPI.CONTACTS;
    String one = "/api/v1/contact/{contact_id}";
    check(f, "GET", "/api/v1/contact/search", "/api/v1/contact/search", () -> ContactExamples.search(client));
    check(f, "POST", "/api/v1/contact/list", "/api/v1/contact/list", () -> ContactExamples.list(client));
    check(f, "GET", one, "/api/v1/contact/contact-1", () -> ContactExamples.get(client, "contact-1"));
    check(f, "POST", "/api/v1/contact", "/api/v1/contact", () -> ContactExamples.add(client));
    check(f, "PATCH", one, "/api/v1/contact/contact-2", () -> ContactExamples.update(client, "contact-2"));
    check(f, "DELETE", one, "/api/v1/contact/contact-3", () -> ContactExamples.remove(client, "contact-3"));
  }

  @Test
  void callConversations() {
    PublicOpenAPI f = PublicOpenAPI.CALL_CONVERSATIONS;
    String one = "/api/v1/call-conversation/{call_conversation_id}";
    check(f, "GET", one, "/api/v1/call-conversation/conv-1",
        () -> CallConversationExamples.get(client, "conv-1"));
    check(f, "GET", one + "/messages/list", "/api/v1/call-conversation/conv-2/messages/list",
        () -> CallConversationExamples.messages(client, "conv-2"));
  }

  @Test
  void faxes() {
    PublicOpenAPI f = PublicOpenAPI.FAX;
    check(f, "POST", "/api/v1/fax/list", "/api/v1/fax/list", () -> FaxExamples.list(client));
    check(f, "GET", "/api/v1/fax/{id}", "/api/v1/fax/fax-1", () -> FaxExamples.get(client, "fax-1"));
    check(f, "GET", "/api/v1/fax/{id}/dl", "/api/v1/fax/fax-2/dl", () -> FaxExamples.link(client, "fax-2"));
  }

  @Test
  void files() {
    PublicOpenAPI f = PublicOpenAPI.FILES;
    String one = "/api/v1/storage/file/{id}";
    check(f, "POST", "/api/v1/storage/file/list", "/api/v1/storage/file/list", () -> FileExamples.list(client));
    check(f, "GET", one, "/api/v1/storage/file/file-1", () -> FileExamples.get(client, "file-1"));
    check(f, "POST", "/api/v1/storage/file", "/api/v1/storage/file", () -> FileExamples.add(client));
    check(f, "POST", "/api/v1/storage/upload", "/api/v1/storage/upload",
        () -> FileExamples.upload(client, "file-2", "invented content".getBytes(StandardCharsets.UTF_8)));
    check(f, "DELETE", one, "/api/v1/storage/file/file-3", () -> FileExamples.remove(client, "file-3"));
  }

  @Test
  void audioFileConversion() {
    check(PublicOpenAPI.AUDIO, "POST", "/api/v1/audio/file", "/api/v1/audio/file",
        () -> AudioFileExamples.convert(client, "file-1"));
  }

  /** Opens the example's subscription, sends the file's 101 message, and returns what it printed. */
  private String subscription(
      PublicOpenAPI file, String template, String path, Function<UBIK, Subscription> example,
      WsServerSetup setup) throws Exception {
    PrintStream out = System.out;
    ByteArrayOutputStream printed = new ByteArrayOutputStream();
    try (WsServer ws = new WsServer()) {
      UBIK wsClient = SubscriptionsTest.newClient(ws);
      setup.routes(ws);
      System.setOut(new PrintStream(printed, true, StandardCharsets.UTF_8));
      try (Subscription subscription = example.apply(wsClient)) {
        WsServer.Peer peer = ws.nextPeer(path, WAIT);
        assertNotNull(peer, "the websocket of " + path);
        file.assertValidRequest("GET", path, peer.opening.query, null, null);
        peer.send(file.getResponseExample(template, "101", "application/json", null));
        long end = System.currentTimeMillis() + WAIT;
        while (printed.size() == 0 && System.currentTimeMillis() < end) {
          Thread.sleep(20);
        }
      } finally {
        System.setOut(out);
      }
    }
    return printed.toString(StandardCharsets.UTF_8);
  }

  interface WsServerSetup {
    void routes(WsServer ws) throws Exception;
  }

  @Test
  void contactSubscription() throws Exception {
    String template = "/api/v1/contact/list/subscribe";
    String printed = subscription(PublicOpenAPI.CONTACTS, template, template, ContactExamples::subscribe,
        ws -> {
          // The listener reads the contact the notice names.
          for (String id : List.of(noticeId())) {
            ws.route("/api/v1/contact/" + id, 200, "application/json",
                PublicOpenAPI.CONTACTS.getResponseExample("/api/v1/contact/{contact_id}", "200", "application/json", null));
          }
        });
    String fullname = com.google.gson.JsonParser.parseString(
            PublicOpenAPI.CONTACTS.getResponseExample("/api/v1/contact/{contact_id}", "200", "application/json", null))
        .getAsJsonObject().get("fullname").getAsString();
    assertEquals("changed: " + fullname, printed.strip());
  }

  private static String noticeId() {
    String example =
        PublicOpenAPI.CONTACTS.getResponseExample("/api/v1/contact/list/subscribe", "101", "application/json", null);
    String data = com.google.gson.JsonParser.parseString(example).getAsJsonObject().get("data_base64").getAsString();
    return com.google.gson.JsonParser.parseString(
            new String(java.util.Base64.getDecoder().decode(data), StandardCharsets.UTF_8))
        .getAsJsonObject().get("id").getAsString();
  }

  @Test
  void callConversationSubscription() throws Exception {
    String template = "/api/v1/call-conversation/{call_conversation_id}/subscribe";
    String id = data(PublicOpenAPI.CALL_CONVERSATIONS, template).get("id").getAsString();
    String list = PublicOpenAPI.CALL_CONVERSATIONS.getResponseExample(
        "/api/v1/call-conversation/{call_conversation_id}/messages/list", "200", "application/json", null);
    String printed = subscription(PublicOpenAPI.CALL_CONVERSATIONS, template,
        "/api/v1/call-conversation/" + id + "/subscribe",
        c -> CallConversationExamples.subscribe(c, id),
        ws -> ws.route("/api/v1/call-conversation/" + id + "/messages/list", 200, "application/json", list));
    int count = com.google.gson.JsonParser.parseString(list).getAsJsonObject().getAsJsonArray("messages").size();
    assertEquals("messages: " + count, printed.strip());
  }

  @Test
  void fileSubscription() throws Exception {
    String printed = subscription(PublicOpenAPI.FILES, "/api/v1/storage/file/{id}/subscribe",
        "/api/v1/storage/file/file-1/subscribe", c -> FileExamples.subscribe(c, "file-1"), ws -> {});
    String status = data(PublicOpenAPI.FILES, "/api/v1/storage/file/{id}/subscribe")
        .getAsJsonObject("file").get("status").getAsString();
    assertEquals(status, printed.strip());
  }

  @Test
  void audioFileSubscription() throws Exception {
    String printed = subscription(PublicOpenAPI.AUDIO, "/api/v1/audio/file/{id}/subscribe",
        "/api/v1/audio/file/audio-1/subscribe", c -> AudioFileExamples.subscribe(c, "audio-1"), ws -> {});
    String status = data(PublicOpenAPI.AUDIO, "/api/v1/audio/file/{id}/subscribe").get("status").getAsString();
    assertEquals(status, printed.strip());
  }

  /** The DATA message of the file's 101 example, decoded. */
  private static com.google.gson.JsonObject data(PublicOpenAPI file, String template) {
    String example = file.getResponseExample(template, "101", "application/json", null);
    String data = com.google.gson.JsonParser.parseString(example).getAsJsonObject().get("data_base64").getAsString();
    return com.google.gson.JsonParser.parseString(
            new String(java.util.Base64.getDecoder().decode(data), StandardCharsets.UTF_8))
        .getAsJsonObject();
  }
}
