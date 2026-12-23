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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.callconversation.Action;
import io.ubik.callconversation.ChangeNotice;
import io.ubik.callconversation.ChangeNoticeResourceType;
import io.ubik.internal.SubscriptionSettings;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.callConversations().subscribe() against a websocket server: the opening, the notices and
 * the refusals. Reconnecting is the shared subscription's, tested in SubscriptionsTest and
 * ContactSubscriptionTest.
 */
class CallConversationSubscriptionTest {

  private static final String ROUTE = "/api/v1/call-conversation/{call_conversation_id}/subscribe";
  private static final String PATH = "/api/v1/call-conversation/conv-1/subscribe";
  private static final long WAIT = 5000;

  private WsServer server;
  private UBIK client;
  private final Recorder recorder = new Recorder();

  @BeforeEach
  void setUp() throws Exception {
    SubscriptionSettings.set(
        new SubscriptionSettings(
            Duration.ofSeconds(2),
            1.5,
            Duration.ofSeconds(2),
            () -> 0.5,
            Duration.ofSeconds(30),
            Duration.ofSeconds(60),
            Duration.ofMillis(1500),
            3,
            Duration.ofMillis(200),
            Duration.ofMillis(200)));
    server = new WsServer();
    client = SubscriptionsTest.newClient(server);
  }

  @AfterEach
  void tearDown() {
    SubscriptionSettings.set(SubscriptionSettings.DEFAULT);
    server.close();
  }

  static final class Recorder implements SubscriptionListener<ChangeNotice> {
    final BlockingQueue<ChangeNotice> notices = new LinkedBlockingQueue<>();

    @Override
    public void onUpdate(ChangeNotice notice) {
      notices.add(notice);
    }

    @Override
    public void onReconnect() {}

    @Override
    public void onError(UBIKException error) {}
  }

  private Subscription subscribe() {
    return client.callConversations().subscribe("conv-1", recorder);
  }

  @Test
  void theOpeningFollowsTheContractAndEachNoticeKeepsEveryValue() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      PublicOpenAPI.CALL_CONVERSATIONS.assertValidRequest("GET", PATH, peer.opening.query, null, null);
      assertEquals("org_id=" + TestKeys.ORG_ID, peer.opening.query);
      assertTrue(peer.opening.header("authorization").startsWith("Bearer "));
      assertEquals(
          "login:" + TestKeys.ORG_ID + ":rw cdr:" + TestKeys.ORG_ID + ":r",
          CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));

      String example =
          PublicOpenAPI.CALL_CONVERSATIONS.getResponseExample(ROUTE, "101", "application/json", null);
      peer.send(example);
      ChangeNotice notice = recorder.notices.poll(WAIT, TimeUnit.MILLISECONDS);
      JsonObject wire =
          JsonParser.parseString(
                  new String(
                      Base64.getDecoder()
                          .decode(JsonParser.parseString(example).getAsJsonObject().get("data_base64").getAsString()),
                      StandardCharsets.UTF_8))
              .getAsJsonObject();
      assertEquals(ChangeNoticeResourceType.CALL_CONVERSATION, notice.getResourceType());
      assertEquals(wire.get("resource_type").getAsString(), notice.getResourceTypeValue());
      assertEquals(Action.ADD, notice.getAction());
      assertEquals(wire.get("org_id").getAsString(), notice.getOrgId());
      assertEquals(wire.get("id").getAsString(), notice.getId());
    }
  }

  @Test
  void anUnknownTypeOrActionReadsAsUnrecognizedAndKeepsItsValue() throws Exception {
    try (Subscription subscription = subscribe()) {
      server.nextPeer(PATH, WAIT)
          .sendData("{\"resource_type\":\"poll\",\"action\":\"MERGE\",\"org_id\":\"o\",\"id\":\"c\"}");
      ChangeNotice notice = recorder.notices.poll(WAIT, TimeUnit.MILLISECONDS);
      assertEquals(ChangeNoticeResourceType.UNRECOGNIZED, notice.getResourceType());
      assertEquals("poll", notice.getResourceTypeValue());
      assertEquals(Action.UNRECOGNIZED, notice.getAction());
      assertEquals("MERGE", notice.getActionValue());
    }
  }

  @Test
  void aKeyWithoutTheCallHistoryRightGetsNoTokenAndOpensNothing() throws Exception {
    try (WsServer other = new WsServer()) {
      other.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK otherClient = SubscriptionsTest.newClient(other);
      UBIKException error =
          assertThrows(
              UBIKException.class,
              () -> otherClient.callConversations().subscribe("conv-1", recorder));
      assertEquals(400, error.getStatusCode());
      assertTrue(error.getMessage().contains("invalid_scope"), error.getMessage());
      assertTrue(other.openings(PATH).isEmpty());
    }
  }

  @Test
  void aConversationThatCantBeOpenedIsNotFound() {
    server.refuseOpening(PATH, 404, "Call conversation not found");
    server.route(PATH, 404, "text/plain", "Call conversation not found");
    UBIKException error = assertThrows(UBIKException.class, this::subscribe);
    assertSame(NotFoundException.class, error.getClass());
  }

  @Test
  void aListenerAndAnIdAreRequired() {
    assertThrows(
        NullPointerException.class, () -> client.callConversations().subscribe("conv-1", null));
    assertThrows(
        IllegalArgumentException.class, () -> client.callConversations().subscribe("..", recorder));
  }
}
