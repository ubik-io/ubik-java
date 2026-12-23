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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.callconversation.CallConversation;
import io.ubik.callconversation.Message;
import io.ubik.callconversation.MessageList;
import io.ubik.callconversation.MessageType;
import io.ubik.internal.Json;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.callConversations() against the public call conversations OpenAPI file: every request is
 * checked against the file, and the answers are its examples. The subscription is in
 * CallConversationSubscriptionTest.
 */
class CallConversationsTest {

  private static final String ONE = "/api/v1/call-conversation/{call_conversation_id}";
  private static final String MESSAGES = ONE + "/messages/list";
  private static final String C1 = "/api/v1/call-conversation/conv-1";
  private static final String C1_MESSAGES = C1 + "/messages/list";
  private static final String READ =
      "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r";
  private static final PublicOpenAPI FILE = PublicOpenAPI.CALL_CONVERSATIONS;

  private StubServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    server.route(
        CdrsTest.TOKEN_PATH, 200, "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    client = CdrsTest.newClient(server);
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private String lastTokenScope() {
    List<StubServer.Request> tokens = server.requests(CdrsTest.TOKEN_PATH);
    return CdrsTest.form(tokens.get(tokens.size() - 1).body, "scope");
  }

  private String example(String path, String status) {
    return FILE.responseExample("GET", path, status, "application/json", null);
  }

  private static String page(String cursor, String... ids) {
    StringBuilder messages = new StringBuilder();
    for (String id : ids) {
      messages.append(messages.length() == 0 ? "" : ",").append("{\"id\":\"").append(id).append("\"}");
    }
    return "{\"messages\":[" + messages + "],\"next_cursor\":\"" + cursor
        + "\",\"read_status_list\":[]}";
  }

  // get

  @Test
  void getFollowsTheContractAndKeepsEveryValue() {
    String example = example(ONE, "200");
    server.route(C1, 200, "text/plain", example);

    CallConversation conversation = client.callConversations().get("conv-1");

    StubServer.Request request = server.requests(C1).get(0);
    assertEquals("GET", request.method);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query);
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(conversation), "$");
  }

  @Test
  void aConversationThatCantBeOpenedIsNotFound() {
    server.route(C1, 404, "text/plain", "Call conversation not found");
    assertThrows(NotFoundException.class, () -> client.callConversations().get("conv-1"));
  }

  @Test
  void anApiKeyWithoutTheCallHistoryRightIsDenied() {
    server.route(
        C1, 403, "text/plain",
        "You need scope 'cdr:" + TestKeys.ORG_ID + ":r' to perform this request");
    UBIKException error =
        assertThrows(UBIKException.class, () -> client.callConversations().get("conv-1"));
    assertSame(PermissionDeniedException.class, error.getClass());
  }

  @Test
  void anIdThatWouldChangeThePathIsRefusedBeforeSending() {
    for (String id : new String[] {"", ".", ".."}) {
      assertThrows(IllegalArgumentException.class, () -> client.callConversations().get(id));
      assertThrows(IllegalArgumentException.class, () -> client.callConversations().listMessages(id));
    }
    assertEquals(0, server.requests(C1).size());
  }

  // listMessages

  @Test
  void listMessagesFollowsTheContractAndKeepsEveryValue() {
    String example = example(MESSAGES, "200");
    server.route(C1_MESSAGES, 200, "text/plain", example);

    MessageList page = client.callConversations().listMessages("conv-1");

    StubServer.Request request = server.requests(C1_MESSAGES).get(0);
    FILE.assertValidRequest("GET", request.path, request.query, null, null);
    assertEquals("org_id=" + TestKeys.ORG_ID, request.query, "the first page sends no cursor");
    assertEquals(READ, lastTokenScope());
    CdrsTest.assertContains(JsonParser.parseString(example), Json.GSON.toJsonTree(page), "$");

    JsonObject first =
        JsonParser.parseString(example).getAsJsonObject().getAsJsonArray("messages").get(0)
            .getAsJsonObject();
    Message message = page.getMessages().get(0);
    assertEquals(MessageType.fromValue(first.get("message_type").getAsString()), message.getMessageType());
    assertEquals(first.get("message_type").getAsString(), message.getMessageTypeValue());
    Map<String, Object> payload = message.getPayload();
    for (String key : first.getAsJsonObject("payload").keySet()) {
      assertEquals(first.getAsJsonObject("payload").get(key).getAsString(), payload.get(key));
    }
  }

  @Test
  void theLastPageHasNoNextPage() {
    server.route(C1_MESSAGES, 200, "text/plain", page("", "m1", "m2"));
    MessageList page = client.callConversations().listMessages("conv-1");
    assertFalse(page.hasNextPage());
    assertEquals("", page.getNextCursor());
    assertNull(page.getNextPage());
    List<String> ids = new ArrayList<>();
    for (Message message : page.iterateAll()) {
      ids.add(message.getId());
    }
    assertEquals(List.of("m1", "m2"), ids);
    assertEquals(1, server.requests(C1_MESSAGES).size(), "an empty cursor ends the loop");
  }

  @Test
  void iterateAllFollowsEachCursorThenStops() {
    server.route(C1_MESSAGES, 200, "text/plain", page("c2", "m1", "m2"));
    server.route(C1_MESSAGES, 200, "text/plain", page("c3", "m3"));
    server.route(C1_MESSAGES, 200, "text/plain", page("", "m4"));

    List<String> ids = new ArrayList<>();
    for (Message message : client.callConversations().listMessages("conv-1").iterateAll()) {
      ids.add(message.getId());
    }

    assertEquals(List.of("m1", "m2", "m3", "m4"), ids);
    List<StubServer.Request> requests = server.requests(C1_MESSAGES);
    assertEquals(3, requests.size());
    String base = "org_id=" + TestKeys.ORG_ID;
    assertEquals(List.of(base, base + "&cursor=c2", base + "&cursor=c3"), queries(requests));
    for (StubServer.Request request : requests) {
      FILE.assertValidRequest("GET", request.path, request.query, null, null);
    }
  }

  @Test
  void aStoredCursorStartsThere() {
    server.route(C1_MESSAGES, 200, "text/plain", page("", "m9"));
    MessageList page = client.callConversations().listMessages("conv-1", "c9");
    assertEquals("m9", page.getMessages().get(0).getId());
    assertEquals(
        List.of("org_id=" + TestKeys.ORG_ID + "&cursor=c9"), queries(server.requests(C1_MESSAGES)));
  }

  @Test
  void anEmptyCursorAsksForTheFirstPageAndNullIsRefused() {
    server.route(C1_MESSAGES, 200, "text/plain", page(""));
    client.callConversations().listMessages("conv-1", "");
    assertEquals(List.of("org_id=" + TestKeys.ORG_ID), queries(server.requests(C1_MESSAGES)));
    assertThrows(
        NullPointerException.class, () -> client.callConversations().listMessages("conv-1", null));
  }

  @Test
  void aConversationBeforeItsFirstStepHasNoMessages() {
    server.route(C1_MESSAGES, 200, "text/plain", page(""));
    MessageList page = client.callConversations().listMessages("conv-1");
    assertTrue(page.getMessages().isEmpty());
    assertTrue(page.getReadStatusList().isEmpty());
    assertFalse(page.iterateAll().iterator().hasNext());
  }

  @Test
  void aCursorTheApiDidntGiveIsA400() {
    String body = FILE.responseExample("GET", MESSAGES, "400", "text/plain", "bad_cursor");
    server.route(C1_MESSAGES, 400, "text/plain", body);
    UBIKException error =
        assertThrows(
            UBIKException.class, () -> client.callConversations().listMessages("conv-1", "nope"));
    assertEquals(400, error.getStatusCode());
    assertTrue(error.getMessage().endsWith(body), error.getMessage());
  }

  @Test
  void aNewMessageTypeReadsAsUnrecognizedAndKeepsItsValue() {
    server.route(
        C1_MESSAGES, 200, "text/plain",
        "{\"messages\":[{\"id\":\"m1\",\"message_type\":\"POLL\",\"payload\":{\"n\":3,\"x\":1.5}}],"
            + "\"next_cursor\":\"\",\"read_status_list\":[]}");
    Message message = client.callConversations().listMessages("conv-1").getMessages().get(0);
    assertEquals(MessageType.UNRECOGNIZED, message.getMessageType());
    assertEquals("POLL", message.getMessageTypeValue());
    assertEquals(3L, message.getPayload().get("n"));
    assertEquals(1.5, message.getPayload().get("x"));
    assertTrue(message.getResourceList().isEmpty());
  }

  private static List<String> queries(List<StubServer.Request> requests) {
    List<String> out = new ArrayList<>();
    for (StubServer.Request request : requests) {
      out.add(request.query);
    }
    return out;
  }
}
