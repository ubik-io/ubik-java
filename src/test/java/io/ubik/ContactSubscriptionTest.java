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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.contact.Action;
import io.ubik.contact.ChangeNotice;
import io.ubik.contact.ChangeNoticeResourceType;
import io.ubik.contact.ContactListener;
import io.ubik.contact.ListSeq;
import io.ubik.internal.SubscriptionSettings;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.contacts().subscribe() against a websocket server: the opening, the notices, and the
 * renewal the server announces with RECONNECT_SOON, with the timings shortened.
 */
class ContactSubscriptionTest {

  private static final String PATH = "/api/v1/contact/list/subscribe";
  private static final long WAIT = 5000;
  /** How long a check that something does NOT happen waits. */
  private static final long QUIET = 400;

  private WsServer server;
  private UBIK client;
  private Recorder recorder;

  /**
   * Openings after the first wait 2 s on the backoff curve, so a renewal that opens sooner shows
   * it didn't wait. The proof delay and the close margin are 200 ms. Silence is 60 s, so no socket
   * is closed for being quiet: only the renewal closes one.
   */
  private static SubscriptionSettings settings() {
    return new SubscriptionSettings(
        Duration.ofSeconds(2),
        1.5,
        Duration.ofSeconds(2),
        () -> 0.5,
        Duration.ofSeconds(30),
        Duration.ofSeconds(60),
        Duration.ofMillis(1500),
        3,
        Duration.ofMillis(200),
        Duration.ofMillis(200));
  }

  @BeforeEach
  void setUp() throws Exception {
    SubscriptionSettings.set(settings());
    server = new WsServer();
    client = SubscriptionsTest.newClient(server);
    recorder = new Recorder();
  }

  @AfterEach
  void tearDown() {
    SubscriptionSettings.set(SubscriptionSettings.DEFAULT);
    server.close();
  }

  static final class Recorder implements SubscriptionListener<ChangeNotice> {
    final BlockingQueue<ChangeNotice> notices = new LinkedBlockingQueue<>();
    final BlockingQueue<String> reconnects = new LinkedBlockingQueue<>();
    final BlockingQueue<UBIKException> errors = new LinkedBlockingQueue<>();

    @Override
    public void onUpdate(ChangeNotice notice) {
      notices.add(notice);
    }

    @Override
    public void onReconnect() {
      reconnects.add("reconnected");
    }

    @Override
    public void onError(UBIKException error) {
      errors.add(error);
    }

    String nextId() throws InterruptedException {
      ChangeNotice notice = notices.poll(WAIT, TimeUnit.MILLISECONDS);
      return notice == null ? null : notice.getId();
    }
  }

  private Subscription subscribe() {
    return client.contacts().subscribe(recorder);
  }

  private static String notice(String id) {
    return "{\"resource_type\":\"CONTACT\",\"action\":\"UPDATE\",\"org_id\":\"" + TestKeys.ORG_ID
        + "\",\"id\":\"" + id + "\"}";
  }

  private static String reconnectSoon(String json) {
    return WsServer.message("RECONNECT_SOON", json);
  }

  /** Sends a PING and waits for its PONG: the client has read every message before it. */
  private static void pingAndWait(WsServer.Peer peer, String id) throws Exception {
    peer.ping("{\"id\":\"" + id + "\"}");
    while (true) {
      String received = peer.nextReceived(WAIT);
      assertNotNull(received, "the PONG of " + id);
      if (received.contains(Base64.getEncoder().encodeToString(("{\"id\":\"" + id + "\"}").getBytes(StandardCharsets.UTF_8)))) {
        return;
      }
    }
  }

  /**
   * Pings until onReconnect comes. A close by the server reaches the client some time after
   * Peer.close() returns; until then a message isn't the "next message" yet.
   */
  private void pingUntilOnReconnect(WsServer.Peer peer) throws Exception {
    long end = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(WAIT);
    for (int i = 0; System.nanoTime() < end; i++) {
      pingAndWait(peer, "until-" + i);
      if (recorder.reconnects.poll(100, TimeUnit.MILLISECONDS) != null) {
        return;
      }
    }
    throw new AssertionError("no onReconnect");
  }

  // The opening and the notices

  @Test
  void theOpeningFollowsTheContractAndEachNoticeKeepsEveryValue() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      PublicOpenAPI.CONTACTS.assertValidRequest("GET", PATH, peer.opening.query, null, null);
      assertEquals("org_id=" + TestKeys.ORG_ID, peer.opening.query);
      assertTrue(peer.opening.header("authorization").startsWith("Bearer "));
      assertEquals(
          "login:" + TestKeys.ORG_ID + ":rw",
          CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));

      String example = PublicOpenAPI.CONTACTS.getResponseExample(PATH, "101", "application/json", null);
      peer.send(example);
      ChangeNotice notice = recorder.notices.poll(WAIT, TimeUnit.MILLISECONDS);
      JsonObject wire =
          JsonParser.parseString(
                  new String(
                      Base64.getDecoder()
                          .decode(JsonParser.parseString(example).getAsJsonObject().get("data_base64").getAsString()),
                      StandardCharsets.UTF_8))
              .getAsJsonObject();
      assertEquals(ChangeNoticeResourceType.fromValue(wire.get("resource_type").getAsString()), notice.getResourceType());
      assertEquals(Action.fromValue(wire.get("action").getAsString()), notice.getAction());
      assertEquals(wire.get("org_id").getAsString(), notice.getOrgId());
      assertEquals(wire.get("id").getAsString(), notice.getId());
      assertEquals(wire.get("seq").getAsLong(), notice.getSeq());
    }
  }

  @Test
  void anUnknownTypeOrActionReadsAsUnrecognizedAndKeepsItsValue() throws Exception {
    try (Subscription subscription = subscribe()) {
      server.nextPeer(PATH, WAIT)
          .sendData("{\"resource_type\":\"GROUP\",\"action\":\"MERGE\",\"org_id\":\"o\",\"id\":\"c\"}");
      ChangeNotice notice = recorder.notices.poll(WAIT, TimeUnit.MILLISECONDS);
      assertEquals(ChangeNoticeResourceType.UNRECOGNIZED, notice.getResourceType());
      assertEquals("GROUP", notice.getResourceTypeValue());
      assertEquals(Action.UNRECOGNIZED, notice.getAction());
      assertEquals("MERGE", notice.getActionValue());
    }
  }

  @Test
  void aTokenThatIsNotAMemberIsRefusedAtTheFirstOpening() {
    String body = "You need scope 'login:" + TestKeys.ORG_ID + ":rw' to perform this request";
    server.refuseOpening(PATH, 403, body);
    server.route(PATH, 403, "text/plain", body);
    UBIKException error = assertThrows(UBIKException.class, this::subscribe);
    assertSame(PermissionDeniedException.class, error.getClass());
    assertEquals(1, server.openings(PATH).size());
  }

  /** What a ContactListener gets, in the order it comes. */
  private static final class Calls implements ContactListener {
    final BlockingQueue<String> calls = new LinkedBlockingQueue<>();

    @Override
    public void onUpdate(ChangeNotice notice) {
      calls.add("update " + notice.getSeq());
    }

    @Override
    public void onReconnect() {
      calls.add("reconnect");
    }

    @Override
    public void onSeq(List<ListSeq> seqList) {
      ListSeq list = seqList.get(0);
      calls.add(seqList.size() + " " + list.getResourceType() + " " + list.getOrgId() + " " + list.getSeq());
      throw new IllegalStateException("the app's bug");
    }

    String next() throws InterruptedException {
      return calls.poll(WAIT, TimeUnit.MILLISECONDS);
    }
  }

  private static String seq(long seq) {
    return WsServer.message(
        "SEQ",
        "{\"seq_list\":[{\"resource_type\":\"CONTACT\",\"org_id\":\"o\",\"seq\":" + seq + "}]}");
  }

  @Test
  void theListsNumberComesAtEachOpeningAndNeverEndsTheSubscription() throws Exception {
    Calls listener = new Calls();
    try (Subscription subscription = client.contacts().subscribe(listener)) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.sendData("{\"resource_type\":\"CONTACT\",\"action\":\"ADD\",\"org_id\":\"o\",\"id\":\"c\",\"seq\":4}");
      first.send(seq(0));
      first.send(WsServer.message("SEQ", "null"));
      first.send(WsServer.message("SEQ", "{}"));
      first.send(WsServer.message("SEQ", "[1"));
      first.send(seq(Long.MAX_VALUE));
      assertEquals("update 4", listener.next(), "a notice can come before the number");
      assertEquals("1 CONTACT o 0", listener.next());
      assertEquals("1 CONTACT o " + Long.MAX_VALUE, listener.next());
      first.close();
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      second.send(seq(5));
      assertEquals("reconnect", listener.next());
      assertEquals("1 CONTACT o 5", listener.next());
      assertNull(listener.calls.poll());
    }
  }

  @Test
  void theNumberComesOnARenewalWhateverTheListenersDeclaredType() throws Exception {
    Calls listener = new Calls();
    SubscriptionListener<ChangeNotice> declared = listener;
    try (Subscription subscription = client.contacts().subscribe(declared)) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(seq(1));
      assertEquals("1 CONTACT o 1", listener.next());
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      second.send(seq(2));
      assertEquals("1 CONTACT o 2", listener.next());
      assertNull(listener.calls.poll(QUIET, TimeUnit.MILLISECONDS), "no onReconnect: nothing was missed");
    }
  }

  @Test
  void aListenerWithoutOnSeqStillGetsTheNotices() throws Exception {
    BlockingQueue<Long> seqs = new LinkedBlockingQueue<>();
    try (Subscription subscription = subscribe();
        Subscription lambda = client.contacts().subscribe(notice -> seqs.add(notice.getSeq()))) {
      for (int i = 0; i < 2; i++) {
        WsServer.Peer peer = server.nextPeer(PATH, WAIT);
        peer.send(seq(7));
        peer.sendData("{\"resource_type\":\"CONTACT\",\"action\":\"ADD\",\"org_id\":\"o\",\"id\":\"c\",\"seq\":8}");
      }
      assertEquals("c", recorder.nextId());
      assertEquals(8L, seqs.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void aListenerIsRequired() {
    assertThrows(NullPointerException.class, () -> client.contacts().subscribe(null));
  }

  // RECONNECT_SOON

  @Test
  void theNextSocketOpensAtOnceAndBothDeliverUntilTheOldOneCloses() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      long sent = System.nanoTime();
      first.send(reconnectSoon("{\"close_in_ms\":1500}"));

      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      assertNotNull(second);
      assertTrue(
          TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sent) < 1500,
          "the renewal didn't wait on the 2 s backoff curve");

      first.sendData(notice("from-old"));
      assertEquals("from-old", recorder.nextId());
      second.sendData(notice("from-new"));
      assertEquals("from-new", recorder.nextId());
      assertFalse(first.awaitClosedByClient(QUIET), "the old socket stays open until its announced close");
    }
  }

  @Test
  void anOldSocketThatShowedItWorkedClosesAtTheAnnouncedTimeWithoutOnReconnect() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      long sent = System.nanoTime();
      first.send(reconnectSoon("{\"close_in_ms\":800}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      Thread.sleep(300); // past the 200 ms proof delay
      pingAndWait(first, "proof");

      assertTrue(first.awaitClosedByClient(WAIT), "closed here after its announced close");
      long closedAfter = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sent);
      assertTrue(closedAfter >= 1000, "not before the announced close and the margin: " + closedAfter + " ms");

      pingAndWait(second, "after");
      second.sendData(notice("still-here"));
      assertEquals("still-here", recorder.nextId());
      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "nothing was missed");
    }
  }

  @Test
  void anOldSocketThatNeverShowedItWorkedCallsOnReconnectAtTheNextMessage() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":300}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);

      assertTrue(first.awaitClosedByClient(WAIT), "closed here after its announced close");
      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "onReconnect waits for a message");
      second.ping("{\"id\":\"p\"}");
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      second.ping("{\"id\":\"q\"}");
      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "called once");
    }
  }

  @Test
  void aMessageBeforeTheProofDelayShowsNothing() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":600}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      pingAndWait(second, "switched"); // the next socket answers only once it is current
      pingAndWait(first, "too-soon"); // right after the switch, under the 200 ms proof delay

      assertTrue(first.awaitClosedByClient(WAIT));
      second.ping("{\"id\":\"p\"}");
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void anOldSocketClosedEarlyCallsOnReconnectAtTheNextMessage() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      pingAndWait(second, "switched");
      Thread.sleep(300);
      pingAndWait(first, "proof");
      first.close(); // long before the announced close: the server may have stopped sending

      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "onReconnect waits for a message");
      pingUntilOnReconnect(second);
      second.sendData(notice("n"));
      assertEquals("n", recorder.nextId());
      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "called once");
      assertNull(server.nextPeer(PATH, QUIET), "the next socket goes on: no reconnection");
    }
  }

  @Test
  void aNextOpeningThatFailsKeepsTheCurrentSocket() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      server.refuseOpening(PATH, 503, "");
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      assertNull(server.nextPeer(PATH, QUIET));
      assertEquals(2, server.openings(PATH).size(), "one renewal opening, refused");

      first.sendData(notice("still-current"));
      assertEquals("still-current", recorder.nextId());
      assertTrue(recorder.reconnects.isEmpty());

      first.close(); // then the normal reconnection runs
      assertNotNull(server.nextPeer(PATH, WAIT));
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void aRenewalOpeningIsNotAskedWhy() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      int plainBefore = server.requests(PATH).size() - server.openings(PATH).size();
      server.refuseOpening(PATH, 503, "");
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      assertNull(server.nextPeer(PATH, QUIET));
      assertEquals(plainBefore, server.requests(PATH).size() - server.openings(PATH).size(), "no plain GET");
    }
  }

  @Test
  void theRetiringSocketsReconnectSoonIsSkipped() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      assertNotNull(server.nextPeer(PATH, WAIT));
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      assertNull(server.nextPeer(PATH, QUIET), "only the current socket starts a renewal");
      assertFalse(first.awaitClosedByClient(100));
    }
  }

  @Test
  void aSecondRenewalWhileTheOldOneRetiresClosesBothOldOnesAndCallsOnReconnect() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      second.send(reconnectSoon("{\"close_in_ms\":30000}"));

      WsServer.Peer third = server.nextPeer(PATH, WAIT);
      assertNotNull(third);
      assertTrue(first.awaitClosedByClient(WAIT), "no time left to see whether it missed an update");
      assertTrue(second.awaitClosedByClient(WAIT), "no proof can be had either: closed at once");
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      assertNull(server.nextPeer(PATH, QUIET), "the third one goes on: no reconnection");
    }
  }

  @Test
  void aMissingOrInvalidCloseInMsTakesOverAtOnce() throws Exception {
    for (String data : new String[] {"{}", "{\"close_in_ms\":0}", "{\"close_in_ms\":-5}",
        "{\"close_in_ms\":\"30000\"}", "null", "not json"}) {
      Recorder each = new Recorder();
      try (Subscription subscription = client.contacts().subscribe(each)) {
        WsServer.Peer first = server.nextPeer(PATH, WAIT);
        first.send(reconnectSoon(data));
        WsServer.Peer second = server.nextPeer(PATH, WAIT);
        assertNotNull(second, data);
        assertTrue(first.awaitClosedByClient(WAIT), data);
        assertEquals("reconnected", each.reconnects.poll(WAIT, TimeUnit.MILLISECONDS), data);
      }
    }
  }

  @Test
  void theCurrentSocketDroppingWhileTheNextOneOpensHandsOverAndCallsOnReconnect() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      server.slowOpening(PATH, 600);
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      Thread.sleep(150); // the renewal opening is underway
      first.close();

      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      assertNotNull(second);
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      second.sendData(notice("n"));
      assertEquals("n", recorder.nextId());
      assertNull(server.nextPeer(PATH, QUIET), "no other reconnection");
    }
  }

  @Test
  void aSuccessorThatDropsEndsTheRetirementWithOneOnReconnect() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      long sent = System.nanoTime();
      // The reconnection below waits 2 s, so the first socket's time ends after it is done.
      first.send(reconnectSoon("{\"close_in_ms\":3000}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      pingAndWait(second, "switched");
      second.close(); // the normal reconnection replaces it

      WsServer.Peer third = server.nextPeer(PATH, WAIT);
      assertNotNull(third);
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      long left = 3600 - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sent);
      assertTrue(left > 300, "the reconnection ended before the first socket's close: " + left + " ms left");
      Thread.sleep(left); // past the first socket's announced close and margin
      pingAndWait(third, "after");
      assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS), "one onReconnect only");
    }
  }

  @Test
  void anEarlyCloseCancelsTheRetirementTimer() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":800}"));
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      pingAndWait(second, "switched");
      first.close(); // early: the timer set for 800 ms + margin must not fire
      pingUntilOnReconnect(second); // the client has handled the close: no retirement left

      second.send(reconnectSoon("{\"close_in_ms\":30000}"));
      assertNotNull(server.nextPeer(PATH, WAIT));
      assertFalse(second.awaitClosedByClient(1500), "the old timer didn't end the second retirement");
    }
  }

  @Test
  void closeDuringARenewalOpeningLeavesNoSocketOpenAndNoCallback() throws Exception {
    Subscription subscription = subscribe();
    WsServer.Peer first = server.nextPeer(PATH, WAIT);
    server.slowOpening(PATH, 600);
    first.send(reconnectSoon("{\"close_in_ms\":30000}"));
    Thread.sleep(150); // the renewal opening is underway
    subscription.close();

    assertTrue(first.awaitClosedByClient(WAIT));
    WsServer.Peer second = server.nextPeer(PATH, WAIT);
    if (second != null) {
      assertTrue(second.awaitClosedByClient(WAIT), "the socket opened after close() is closed");
    }
    assertNull(recorder.reconnects.poll(QUIET, TimeUnit.MILLISECONDS));
    assertNull(server.nextPeer(PATH, QUIET));
  }

  @Test
  void closeClosesBothSockets() throws Exception {
    WsServer.Peer first;
    WsServer.Peer second;
    try (Subscription subscription = subscribe()) {
      first = server.nextPeer(PATH, WAIT);
      first.send(reconnectSoon("{\"close_in_ms\":30000}"));
      second = server.nextPeer(PATH, WAIT);
      pingAndWait(second, "open");
    }
    assertTrue(first.awaitClosedByClient(WAIT));
    assertTrue(second.awaitClosedByClient(WAIT));
    assertNull(server.nextPeer(PATH, QUIET));
  }
}
