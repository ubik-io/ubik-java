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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.internal.SubscriptionSettings;
import io.ubik.storage.FileUpdate;
import io.ubik.storage.Status;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The websocket subscriptions, through client.storage().subscribe(), against
 * a websocket server: openings, messages, reconnections and every refusal
 * rule, with the timings shortened.
 */
class SubscriptionsTest {

  static final String FILE_ID = "c5d1e8a2-3f7b-4b9c-8e6d-2a4f1c7b9e30";
  static final String PATH = "/api/v1/storage/file/" + FILE_ID + "/subscribe";
  static final String TEMPLATE = "/api/v1/storage/file/{id}/subscribe";
  static final long WAIT = 5000;

  private WsServer server;
  private UBIK client;
  private Recorder recorder;

  /** Short timings: 20 ms first delay, 100 ms cap, no jitter, 400 ms silence, 500 ms opening. */
  static SubscriptionSettings fast() {
    return settings(Duration.ofMillis(20), Duration.ofMillis(100), Duration.ofSeconds(10));
  }

  static SubscriptionSettings settings(Duration initial, Duration max, Duration healthy) {
    return new SubscriptionSettings(
        initial, 1.5, max, () -> 0.5, healthy, Duration.ofMillis(400), Duration.ofMillis(500), 3);
  }

  static UBIK newClient(WsServer server) {
    server.route(
        CdrsTest.TOKEN_PATH,
        200,
        "text/plain",
        PublicOpenAPI.AUTH.postResponseExample(CdrsTest.TOKEN_PATH, "200", null));
    return UBIKOptions.newBuilder()
        .setOrgId(TestKeys.ORG_ID)
        .setCredentials(TestKeys.credentials())
        .setHost(server.host())
        .build()
        .getService();
  }

  /** The 101 example: a DATA message of a file SCANNING. */
  static String example() {
    return PublicOpenAPI.FILES.getResponseExample(TEMPLATE, "101", "application/json", null);
  }

  /** The example's update, with the file's status replaced. */
  static String update(String status) {
    JsonObject message = JsonParser.parseString(example()).getAsJsonObject();
    String json =
        new String(Base64.getDecoder().decode(message.get("data_base64").getAsString()), StandardCharsets.UTF_8);
    JsonObject update = JsonParser.parseString(json).getAsJsonObject();
    update.getAsJsonObject("file").addProperty("status", status);
    return update.toString();
  }

  /** Records what the listener gets, and on which thread. */
  static final class Recorder implements SubscriptionListener<FileUpdate> {
    final BlockingQueue<FileUpdate> updates = new LinkedBlockingQueue<>();
    final BlockingQueue<String> reconnects = new LinkedBlockingQueue<>();
    final BlockingQueue<UBIKException> errors = new LinkedBlockingQueue<>();
    final List<Thread> threads = new CopyOnWriteArrayList<>();

    @Override
    public void onUpdate(FileUpdate update) {
      threads.add(Thread.currentThread());
      updates.add(update);
    }

    @Override
    public void onReconnect() {
      threads.add(Thread.currentThread());
      reconnects.add("reconnected");
    }

    @Override
    public void onError(UBIKException error) {
      threads.add(Thread.currentThread());
      errors.add(error);
    }

    FileUpdate nextUpdate() throws InterruptedException {
      return updates.poll(WAIT, TimeUnit.MILLISECONDS);
    }
  }

  @BeforeEach
  void setUp() throws Exception {
    SubscriptionSettings.set(fast());
    server = new WsServer();
    client = newClient(server);
    recorder = new Recorder();
  }

  @AfterEach
  void tearDown() {
    SubscriptionSettings.set(SubscriptionSettings.DEFAULT);
    server.close();
  }

  private Subscription subscribe() {
    return client.storage().subscribe(FILE_ID, recorder);
  }

  @Test
  void theOpeningFollowsTheContractWithTheTokenInItsHeaderOnly() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      assertNotNull(peer);
      PublicOpenAPI.FILES.assertValidRequest("GET", PATH, peer.opening.query, null, null);
      assertEquals("org_id=" + TestKeys.ORG_ID, peer.opening.query);
      assertTrue(peer.opening.header("authorization").startsWith("Bearer "));
      assertTrue(peer.opening.header("user-agent").startsWith("ubik-java/"));
      assertEquals(
          "login:" + TestKeys.ORG_ID + ":rw",
          CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));
    }
  }

  @Test
  void dataMessagesComeInOrderWithEveryValue() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      peer.send(example());
      peer.sendData(update("DONE"));

      FileUpdate first = recorder.nextUpdate();
      String json =
          new String(
              Base64.getDecoder()
                  .decode(JsonParser.parseString(example()).getAsJsonObject().get("data_base64").getAsString()),
              StandardCharsets.UTF_8);
      JsonObject expected = JsonParser.parseString(json).getAsJsonObject();
      assertEquals(expected.get("request_id").getAsString(), first.getRequestId());
      assertEquals(expected.get("issuer_email").getAsString(), first.getIssuerEmail());
      JsonObject file = expected.getAsJsonObject("file");
      assertEquals(file.get("id").getAsString(), first.getFile().getId());
      assertEquals(Status.SCANNING, first.getFile().getStatus());
      assertEquals(file.get("size_in_bytes").getAsLong(), first.getFile().getSizeInBytes());
      assertEquals(file.get("sha256_sum").getAsString(), first.getFile().getSha256Sum());
      assertEquals(file.get("creation_timestamp_milli").getAsLong(), first.getFile().getCreationTimestampMilli());
      assertEquals(List.of("login:" + file.get("org_id").getAsString() + ":rw"), first.getFile().getShareWithScopeList());
      assertTrue(first.getFile().getShareWithUserIdList().isEmpty());
      assertEquals(Status.DONE, recorder.nextUpdate().getFile().getStatus());
    }
  }

  @Test
  void aMessageInPartsIsJoined() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      String message = WsServer.message("DATA", update("UPLOADING"));
      peer.sendInParts(message.substring(0, 10), message.substring(10));
      assertEquals(Status.UPLOADING, recorder.nextUpdate().getFile().getStatus());
    }
  }

  @Test
  void aPingGetsAPongWithTheSameData() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      peer.send("{\"type\":\"PING\",\"data_base64\":\"eyJ0IjoxfQ==\"}");
      JsonObject pong = JsonParser.parseString(peer.nextReceived(WAIT)).getAsJsonObject();
      assertEquals("PONG", pong.get("type").getAsString());
      assertEquals("eyJ0IjoxfQ==", pong.get("data_base64").getAsString());
      // Several in a row: each is answered, one send at a time.
      for (int i = 0; i < 5; i++) {
        peer.ping("{\"n\":" + i + "}");
      }
      for (int i = 0; i < 5; i++) {
        assertNotNull(peer.nextReceived(WAIT));
      }
    }
  }

  @Test
  void unknownTypesAndBrokenMessagesAreSkipped() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      peer.send(WsServer.message("SOMETHING_NEW", update("DONE")));
      peer.send("not json");
      peer.send("[1,2]");
      peer.send("{\"type\":\"DATA\",\"data_base64\":\"%%%\"}");
      peer.send("{\"type\":\"DATA\"}");
      peer.send("{\"type\":\"PING\"}");
      peer.sendData("not json either");
      peer.sendData("null");
      peer.sendData(update("UPLOADING"));
      assertEquals(Status.UPLOADING, recorder.nextUpdate().getFile().getStatus());
      assertNull(recorder.updates.poll(200, TimeUnit.MILLISECONDS));
      assertTrue(recorder.reconnects.isEmpty());
      assertNull(peer.nextReceived(0), "a PING without data gets no PONG");
    }
  }

  @Test
  void aCloseReconnectsAndCallsOnReconnect() throws Exception {
    try (Subscription subscription = subscribe()) {
      server.nextPeer(PATH, WAIT).close();
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      assertNotNull(second, "reconnected");
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      second.sendData(update("DONE"));
      assertEquals(Status.DONE, recorder.nextUpdate().getFile().getStatus());
    }
  }

  @Test
  void aDroppedConnectionReconnects() throws Exception {
    try (Subscription subscription = subscribe()) {
      server.nextPeer(PATH, WAIT).drop();
      assertNotNull(server.nextPeer(PATH, WAIT));
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void silenceReconnectsAndMessagesKeepItOpen() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      // A PING every 150 ms for 1 s, under the 400 ms limit: the socket stays.
      for (int i = 0; i < 7; i++) {
        peer.ping("{}");
        Thread.sleep(150);
      }
      assertNull(server.nextPeer(PATH, 0));
      // Then silence: dropped, and opened again.
      assertTrue(peer.awaitClosedByClient(WAIT));
      assertNotNull(server.nextPeer(PATH, WAIT));
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void theListenerIsCalledOnADaemonThreadThatIsNotTheCallers() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      peer.sendData(update("DONE"));
      recorder.nextUpdate();
      Thread thread = recorder.threads.get(0);
      assertNotEquals(Thread.currentThread(), thread);
      assertTrue(thread.isDaemon());
    }
  }

  @Test
  void aListenerThatThrowsGetsTheNextUpdatesOnTheSameThread() throws Exception {
    BlockingQueue<Status> statuses = new LinkedBlockingQueue<>();
    try (Subscription subscription =
        client.storage().subscribe(FILE_ID, update -> {
          // The thread first: the status wakes the test, which then reads the threads.
          recorder.threads.add(Thread.currentThread());
          statuses.add(update.getFile().getStatus());
          throw new IllegalStateException("a bug in the caller's code");
        })) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      peer.sendData(update("UPLOADING"));
      peer.sendData(update("DONE"));
      assertEquals(Status.UPLOADING, statuses.poll(WAIT, TimeUnit.MILLISECONDS));
      assertEquals(Status.DONE, statuses.poll(WAIT, TimeUnit.MILLISECONDS));
      assertSame(recorder.threads.get(0), recorder.threads.get(1), "caught: the thread goes on");
    }
  }

  @Test
  void aSocketThatNeverSendsAnythingIsDroppedToo() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      assertTrue(peer.awaitClosedByClient(WAIT));
      assertNotNull(server.nextPeer(PATH, WAIT));
    }
  }

  @Test
  void onReconnectMayBlockAndCallTheApi() throws Exception {
    server.route("/api/v1/storage/file/" + FILE_ID, 200, "application/json",
        PublicOpenAPI.FILES.getResponseExample("/api/v1/storage/file/{id}", "200", "application/json", null));
    BlockingQueue<Object> calls = new LinkedBlockingQueue<>();
    SubscriptionListener<FileUpdate> listener =
        new SubscriptionListener<FileUpdate>() {
          @Override
          public void onUpdate(FileUpdate update) {
            calls.add(update.getFile().getStatus());
          }

          @Override
          public void onReconnect() {
            calls.add(client.storage().get(FILE_ID).getStatus());
          }
        };
    try (Subscription subscription = client.storage().subscribe(FILE_ID, listener)) {
      server.nextPeer(PATH, WAIT).close();
      WsServer.Peer second = server.nextPeer(PATH, WAIT);
      second.sendData(update("UPLOADING"));
      assertEquals(Status.DONE, calls.poll(WAIT, TimeUnit.MILLISECONDS), "the read in onReconnect comes first");
      assertEquals(Status.UPLOADING, calls.poll(WAIT, TimeUnit.MILLISECONDS));
    }
  }

  @Test
  void eachRefusalForGoodThrowsAtTheFirstOpening() {
    assertRefused(404, "Not member of org\n", NotFoundException.class);
    assertRefused(403, "Forbidden\n", PermissionDeniedException.class);
    assertRefused(410, "", UBIKException.class);
    assertRefused(500, "", UBIKException.class);
    assertRefused(400, "Missing org_id\n", UBIKException.class);
  }

  private void assertRefused(int status, String body, Class<? extends UBIKException> type) {
    String id = "refused-" + status;
    String path = "/api/v1/storage/file/" + id + "/subscribe";
    server.refuseOpening(path, status, body);
    server.route(path, status, "text/plain", body);
    UBIKException error =
        assertThrows(UBIKException.class, () -> client.storage().subscribe(id, recorder));
    assertSame(type, error.getClass(), "status " + status);
    assertEquals(status, error.getStatusCode());
    assertEquals(1, server.openings(path).size(), "no second opening after " + status);
  }

  @Test
  void aBusyRouteIsTriedAgainUntilItOpens() throws Exception {
    server.refuseOpening(PATH, 502, "");
    server.route(PATH, 502, "text/plain", "");
    server.route(PATH, 400, "text/plain", "Bad Request\n");
    try (Subscription subscription = subscribe()) {
      assertEquals(2, server.openings(PATH).size());
    }
  }

  @Test
  void aStoppingServiceCountsAsOneThatWouldOpen() throws Exception {
    server.refuseOpening(PATH, 503, "");
    server.route(PATH, 503, "text/plain", "");
    try (Subscription subscription = subscribe()) {
      assertEquals(2, server.openings(PATH).size());
    }
  }

  @Test
  void threeOpeningsRefusedWithA429ThrowTheLastRefusal() {
    for (int i = 0; i < 3; i++) {
      server.refuseOpening(PATH, 429, "");
    }
    server.route(PATH, 429, "text/plain", "Too many requests");
    UBIKException error = assertThrows(UBIKException.class, this::subscribe);
    assertEquals(429, error.getStatusCode());
    assertEquals(3, server.openings(PATH).size());
  }

  @Test
  void threeOpeningsWithNoRefusalThrowAConnectionException() {
    for (int i = 0; i < 3; i++) {
      server.refuseOpening(PATH, 400, "Bad Request\n");
    }
    ConnectionException error = assertThrows(ConnectionException.class, this::subscribe);
    assertEquals(
        "The websocket " + PATH + " was never accepted: 3 openings failed while the route answered a plain"
            + " GET as one it would open (400 Bad Request)",
        error.getMessage());
  }

  @Test
  void openingsThatTimeOutAreCountedInTheMessage() {
    for (int i = 0; i < 3; i++) {
      server.hangOpening(PATH);
    }
    ConnectionException error = assertThrows(ConnectionException.class, this::subscribe);
    assertTrue(
        error.getMessage().contains("3 openings failed, 3 of them timed out after 500 ms,"), error.getMessage());
  }

  @Test
  void aRefusedTokenGetsOneNewOneThenOpens() throws Exception {
    server.refuseOpening(PATH, 401, "");
    // The plain GET gets a new token itself, and is refused again.
    server.route(PATH, 401, "text/plain", "Unauthorized");
    server.route(PATH, 401, "text/plain", "Unauthorized");
    server.route(PATH, 400, "text/plain", "Bad Request\n");
    try (Subscription subscription = subscribe()) {
      assertEquals(2, server.openings(PATH).size());
      // The first token; the plain GET's own new one; then the subscription's.
      assertEquals(3, server.requests(CdrsTest.TOKEN_PATH).size());
    }
  }

  @Test
  void aRefusedTokenOnALaterReconnectionGetsANewOneAgain() throws Exception {
    server.refuseOpening(PATH, 401, "");
    server.route(PATH, 401, "text/plain", "Unauthorized");
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      // An opening resets the count: another 401 later gets one new token again.
      server.refuseOpening(PATH, 401, "");
      peer.close();
      assertNotNull(server.nextPeer(PATH, WAIT));
      assertEquals("reconnected", recorder.reconnects.poll(WAIT, TimeUnit.MILLISECONDS));
      assertTrue(recorder.errors.isEmpty());
    }
  }

  @Test
  void threeOpeningsWhileTheServiceIsStoppingThrowAConnectionException() {
    for (int i = 0; i < 3; i++) {
      server.refuseOpening(PATH, 503, "");
    }
    server.route(PATH, 503, "text/plain", "");
    // A 503 means it would open: not a refusal to throw.
    assertThrows(ConnectionException.class, this::subscribe);
    assertEquals(3, server.openings(PATH).size());
  }

  @Test
  void aTokenRefusedTwiceInARowStops() {
    server.refuseOpening(PATH, 401, "");
    server.refuseOpening(PATH, 401, "");
    server.route(PATH, 401, "text/plain", "Unauthorized");
    UBIKException error = assertThrows(UBIKException.class, this::subscribe);
    assertEquals(401, error.getStatusCode());
    assertEquals(2, server.openings(PATH).size());
  }

  @Test
  void aFailingTokenEndpointIsTriedAgain() throws Exception {
    try (WsServer other = new WsServer()) {
      other.route(CdrsTest.TOKEN_PATH, 500, "text/plain", "{\"error\":\"server_error\"}");
      UBIK otherClient = newClient(other);
      try (Subscription subscription = otherClient.storage().subscribe(FILE_ID, recorder)) {
        assertEquals(1, other.openings(PATH).size());
        assertEquals(2, other.requests(CdrsTest.TOKEN_PATH).size());
      }
    }
  }

  @Test
  void aTokenTheTokenEndpointRefusesStops() throws Exception {
    try (WsServer other = new WsServer()) {
      other.route(CdrsTest.TOKEN_PATH, 400, "application/json", "{\"error\":\"invalid_scope\"}");
      UBIK otherClient = newClient(other);
      // The 400 is answered first; newClient's 200 would only come after it.
      UBIKException error =
          assertThrows(UBIKException.class, () -> otherClient.storage().subscribe(FILE_ID, recorder));
      assertEquals(400, error.getStatusCode());
      assertTrue(other.openings(PATH).isEmpty());
    }
  }

  @Test
  void aReconnectionRefusedForGoodCallsOnErrorAndCloses() throws Exception {
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      server.refuseOpening(PATH, 404, "");
      server.route(PATH, 404, "text/plain", "Not found\n");
      peer.close();
      UBIKException error = recorder.errors.poll(WAIT, TimeUnit.MILLISECONDS);
      assertTrue(error instanceof NotFoundException, String.valueOf(error));
      Thread.sleep(300);
      assertEquals(2, server.openings(PATH).size(), "closed: no more openings");
      assertTrue(recorder.reconnects.isEmpty());
      Thread thread = recorder.threads.get(recorder.threads.size() - 1);
      thread.join(WAIT);
      assertFalse(thread.isAlive(), "closed: its thread ends");
    }
  }

  @Test
  void a429OnAReconnectionWaitsTheMost() throws Exception {
    SubscriptionSettings.set(settings(Duration.ofMillis(20), Duration.ofMillis(600), Duration.ofSeconds(10)));
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      server.refuseOpening(PATH, 429, "");
      server.route(PATH, 429, "text/plain", "Too many requests");
      server.route(PATH, 400, "text/plain", "Bad Request\n");
      peer.close();
      long refusedAt = waitForOpenings(2);
      assertNotNull(server.nextPeer(PATH, WAIT));
      long gap = System.nanoTime() / 1_000_000 - refusedAt;
      assertTrue(gap >= 450, "the next opening waited the most (600 ms): " + gap);
    }
  }

  @Test
  void aSocketOpenLongEnoughResetsTheCurve() throws Exception {
    SubscriptionSettings.set(settings(Duration.ofMillis(800), Duration.ofSeconds(2), Duration.ofMillis(50)));
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      Thread.sleep(200);
      long droppedAt = System.nanoTime() / 1_000_000;
      peer.close();
      assertNotNull(server.nextPeer(PATH, WAIT));
      long gap = System.nanoTime() / 1_000_000 - droppedAt;
      assertTrue(gap < 400, "healthy: no wait (" + gap + " ms)");
    }
  }

  @Test
  void aSocketDroppedSoonWaitsOnTheCurve() throws Exception {
    SubscriptionSettings.set(settings(Duration.ofMillis(800), Duration.ofSeconds(2), Duration.ofSeconds(10)));
    try (Subscription subscription = subscribe()) {
      WsServer.Peer peer = server.nextPeer(PATH, WAIT);
      Thread.sleep(200);
      long droppedAt = System.nanoTime() / 1_000_000;
      peer.close();
      assertNotNull(server.nextPeer(PATH, WAIT));
      long gap = System.nanoTime() / 1_000_000 - droppedAt;
      assertTrue(gap >= 450, "the 800 ms delay less the 200 ms open: " + gap);
    }
  }

  private long waitForOpenings(int count) throws InterruptedException {
    long end = System.currentTimeMillis() + WAIT;
    while (server.openings(PATH).size() < count && System.currentTimeMillis() < end) {
      Thread.sleep(5);
    }
    return System.nanoTime() / 1_000_000;
  }

  @Test
  void closeClosesTheSocketAndStopsReconnecting() throws Exception {
    Subscription subscription = subscribe();
    WsServer.Peer peer = server.nextPeer(PATH, WAIT);
    subscription.close();
    subscription.close();
    assertTrue(peer.awaitClosedByClient(WAIT));
    Thread.sleep(300);
    assertEquals(1, server.openings(PATH).size());
    assertTrue(recorder.reconnects.isEmpty());
  }

  @Test
  void closeDuringAPauseStopsTheReconnection() throws Exception {
    SubscriptionSettings.set(settings(Duration.ofMillis(400), Duration.ofSeconds(1), Duration.ofSeconds(10)));
    Subscription subscription = subscribe();
    server.nextPeer(PATH, WAIT).close();
    Thread.sleep(100);
    subscription.close();
    Thread.sleep(700);
    assertEquals(1, server.openings(PATH).size());
    assertTrue(recorder.reconnects.isEmpty());
  }

  @Test
  void closeDuringAnOpeningEndsIt() throws Exception {
    SubscriptionSettings.set(
        new SubscriptionSettings(Duration.ofMillis(20), 1.5, Duration.ofMillis(100), () -> 0.5,
            Duration.ofSeconds(10), Duration.ofMillis(400), Duration.ofSeconds(20), 3));
    Subscription subscription = subscribe();
    WsServer.Peer peer = server.nextPeer(PATH, WAIT);
    peer.sendData(update("UPLOADING"));
    recorder.nextUpdate();
    server.hangOpening(PATH);
    peer.close();
    waitForOpenings(2);
    long start = System.nanoTime();
    subscription.close();
    Thread thread = recorder.threads.get(0);
    thread.join(WAIT);
    assertFalse(thread.isAlive(), "the opening stopped at once");
    assertTrue((System.nanoTime() - start) / 1_000_000 < 2000);
    Thread.sleep(300);
    assertEquals(2, server.openings(PATH).size());
    assertTrue(recorder.reconnects.isEmpty());
    assertTrue(recorder.errors.isEmpty());
  }

  @Test
  void anInterruptedSubscribeThrowsAndKeepsTheFlag() throws Exception {
    SubscriptionSettings.set(
        new SubscriptionSettings(Duration.ofMillis(20), 1.5, Duration.ofMillis(100), () -> 0.5,
            Duration.ofSeconds(10), Duration.ofMillis(400), Duration.ofSeconds(20), 3));
    server.hangOpening(PATH);
    AtomicReference<Object> outcome = new AtomicReference<>();
    CountDownLatch done = new CountDownLatch(1);
    Thread caller =
        new Thread(() -> {
          try {
            subscribe();
            outcome.set("opened");
          } catch (UBIKException e) {
            outcome.set(Thread.currentThread().isInterrupted() ? e : "flag lost");
          }
          done.countDown();
        });
    caller.start();
    waitForOpenings(1);
    caller.interrupt();
    assertTrue(done.await(WAIT, TimeUnit.MILLISECONDS));
    assertTrue(outcome.get() instanceof UBIKException, String.valueOf(outcome.get()));
    assertFalse(outcome.get() instanceof ConnectionException);
    Thread.sleep(200);
    assertEquals(1, server.openings(PATH).size());
  }

  @Test
  void aListenerIsRequired() {
    assertThrows(NullPointerException.class, () -> client.storage().subscribe(FILE_ID, null));
    assertThrows(IllegalArgumentException.class, () -> client.storage().subscribe("..", recorder));
  }
}
