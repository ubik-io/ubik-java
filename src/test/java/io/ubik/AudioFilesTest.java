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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.ubik.audio.AddAudioFileResponse;
import io.ubik.audio.AudioFiles;
import io.ubik.audio.ConversionStatus;
import io.ubik.audio.ConversionUpdate;
import io.ubik.internal.Json;
import io.ubik.internal.SubscriptionSettings;
import io.ubik.storage.FileStatusException;
import io.ubik.storage.PublicGetFileResponse;
import io.ubik.storage.Status;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * client.audio() against the public audio files and files OpenAPI files:
 * add and subscribe, and upload() end to end against a websocket server.
 */
class AudioFilesTest {

  private static final String ADD_FILE = "/api/v1/storage/file";
  private static final String UPLOAD = "/api/v1/storage/upload";
  private static final String CONVERT = "/api/v1/audio/file";
  private static final String FILE_ID = "1f6b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d";
  private static final String AUDIO_ID = "5a4b3c2d-1e0f-4a9b-8c7d-6e5f4a3b2c1d";
  private static final String FILE_SUBSCRIBE = "/api/v1/storage/file/" + FILE_ID + "/subscribe";
  private static final String AUDIO_SUBSCRIBE = "/api/v1/audio/file/" + AUDIO_ID + "/subscribe";
  private static final long WAIT = SubscriptionsTest.WAIT;
  private static final byte[] CONTENT = "ID3 fake mp3".getBytes(StandardCharsets.UTF_8);

  private WsServer server;
  private UBIK client;

  @BeforeEach
  void setUp() throws Exception {
    SubscriptionSettings.set(SubscriptionsTest.fast());
    server = new WsServer();
    client = SubscriptionsTest.newClient(server);
  }

  @AfterEach
  void tearDown() {
    SubscriptionSettings.set(SubscriptionSettings.DEFAULT);
    server.close();
  }

  // The examples, with this test's ids and statuses.

  private static String added() {
    JsonObject file = JsonParser.parseString(PublicOpenAPI.FILES.postResponseExample(ADD_FILE, "201", null))
        .getAsJsonObject();
    file.addProperty("id", FILE_ID);
    return file.toString();
  }

  private static String read(String id, String status) {
    JsonObject file =
        JsonParser.parseString(
                PublicOpenAPI.FILES.getResponseExample("/api/v1/storage/file/{id}", "200", "application/json", null))
            .getAsJsonObject();
    file.addProperty("id", id);
    file.addProperty("status", status);
    return file.toString();
  }

  private static String converting(String status) {
    JsonObject audio = JsonParser.parseString(PublicOpenAPI.AUDIO.postResponseExample(CONVERT, "201", null))
        .getAsJsonObject();
    audio.addProperty("id", AUDIO_ID);
    audio.addProperty("status", status);
    return audio.toString();
  }

  private static String conversionExampleJson() {
    String message =
        PublicOpenAPI.AUDIO.getResponseExample("/api/v1/audio/file/{id}/subscribe", "101", "application/json", null);
    return new String(
        Base64.getDecoder().decode(JsonParser.parseString(message).getAsJsonObject().get("data_base64").getAsString()),
        StandardCharsets.UTF_8);
  }

  private static String conversion(String status) {
    JsonObject update = JsonParser.parseString(conversionExampleJson()).getAsJsonObject();
    update.addProperty("status", status);
    update.getAsJsonObject("audio_file").addProperty("id", AUDIO_ID);
    return update.toString();
  }

  private static String fileUpdate(String status) {
    JsonObject update = JsonParser.parseString(SubscriptionsTest.update(status)).getAsJsonObject();
    update.getAsJsonObject("file").addProperty("id", FILE_ID);
    return update.toString();
  }

  /** The happy routes: the file added, uploaded, converted and read. */
  private void routeEverything(String conversionStatus) {
    server.route(ADD_FILE, 201, "application/json", added());
    server.route(UPLOAD, 200, "application/json", "{}");
    server.route(CONVERT, 201, "application/json", converting(conversionStatus));
    server.route("/api/v1/storage/file/" + AUDIO_ID, 200, "application/json", read(AUDIO_ID, "DONE"));
  }

  private CompletableFuture<PublicGetFileResponse> uploadInBackground(Duration timeout) {
    CompletableFuture<PublicGetFileResponse> result = new CompletableFuture<>();
    Thread thread =
        new Thread(() -> {
          try {
            result.complete(client.audio().upload(CONTENT, "Main menu greeting.mp3", timeout));
          } catch (Throwable e) {
            result.completeExceptionally(e);
          }
        });
    thread.setDaemon(true);
    thread.start();
    return result;
  }

  private CompletableFuture<PublicGetFileResponse> uploadInBackground() {
    return uploadInBackground(AudioFiles.DEFAULT_UPLOAD_TIMEOUT);
  }

  private void awaitRequest(String path) throws InterruptedException {
    long end = System.currentTimeMillis() + WAIT;
    while (server.requests(path).isEmpty() && System.currentTimeMillis() < end) {
      Thread.sleep(5);
    }
    assertFalse(server.requests(path).isEmpty(), "no request to " + path);
  }

  private static Throwable failure(CompletableFuture<?> result) throws Exception {
    try {
      result.get(WAIT, TimeUnit.MILLISECONDS);
    } catch (ExecutionException e) {
      return e.getCause();
    }
    throw new AssertionError("no failure");
  }

  @Test
  void addFollowsTheContractAndKeepsEveryValue() {
    String example = PublicOpenAPI.AUDIO.postResponseExample(CONVERT, "201", null);
    server.route(CONVERT, 201, "application/json", example);

    AddAudioFileResponse audio = client.audio().add(FILE_ID);

    String text = server.requests(CONVERT).get(0).text();
    PublicOpenAPI.AUDIO.assertValidRequest("POST", CONVERT, "application/json", text);
    assertEquals("{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"file_id\":\"" + FILE_ID + "\"}", text);
    assertEquals(
        "login:" + TestKeys.ORG_ID + ":rw",
        CdrsTest.form(server.requests(CdrsTest.TOKEN_PATH).get(0).text(), "scope"));
    CdrsTest.assertContains(JsonParser.parseString(example), JsonParser.parseString(Json.GSON.toJson(audio)), "$");
    assertEquals(Status.WAITING_FOR_UPLOAD, audio.getStatus());
    assertTrue(audio.getShareWithUserIdList().isEmpty(), "null reads as empty");
  }

  @Test
  void addAnswersNotFoundAndRefusesNull() {
    server.route(CONVERT, 404, "text/plain", "Unknown file\n");
    assertThrows(NotFoundException.class, () -> client.audio().add(FILE_ID));
    assertThrows(NullPointerException.class, () -> client.audio().add(null));
  }

  @Test
  void subscribeFollowsTheContractAndGivesEachStep() throws Exception {
    BlockingQueue<ConversionUpdate> updates = new LinkedBlockingQueue<>();
    try (Subscription subscription = client.audio().subscribe(AUDIO_ID, updates::add)) {
      WsServer.Peer peer = server.nextPeer(AUDIO_SUBSCRIBE, WAIT);
      PublicOpenAPI.AUDIO.assertValidRequest("GET", AUDIO_SUBSCRIBE, peer.opening.query, null, null);
      assertEquals("org_id=" + TestKeys.ORG_ID, peer.opening.query);
      peer.send(PublicOpenAPI.AUDIO.getResponseExample("/api/v1/audio/file/{id}/subscribe", "101", "application/json", null));
      ConversionUpdate update = updates.poll(WAIT, TimeUnit.MILLISECONDS);
      CdrsTest.assertContains(
          JsonParser.parseString(conversionExampleJson()), JsonParser.parseString(Json.GSON.toJson(update)), "$");
      assertEquals(
          JsonParser.parseString(conversionExampleJson()).getAsJsonObject().get("status").getAsString(),
          update.getStatus().getValue());
      // A message naming the audio file by id alone.
      JsonObject idAlone = JsonParser.parseString(conversion("CONVERTING_AUDIO")).getAsJsonObject();
      JsonObject audioFile = new JsonObject();
      audioFile.addProperty("id", AUDIO_ID);
      audioFile.addProperty("org_id", TestKeys.ORG_ID);
      audioFile.addProperty("status", "");
      audioFile.addProperty("context", "");
      idAlone.add("audio_file", audioFile);
      peer.sendData(idAlone.toString());
      ConversionUpdate second = updates.poll(WAIT, TimeUnit.MILLISECONDS);
      assertEquals(ConversionStatus.CONVERTING_AUDIO, second.getStatus());
      assertEquals(Status.UNSPECIFIED, second.getAudioFile().getStatus());
      assertEquals("", second.getAudioFile().getStatusValue());
    }
    assertThrows(NullPointerException.class, () -> client.audio().subscribe(AUDIO_ID, null));
  }

  @Test
  void uploadAddsFollowsUploadsConvertsAndReadsInThatOrder() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();

    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("SCANNING"));
    filePeer.sendData(fileUpdate("DONE"));
    assertTrue(filePeer.awaitClosedByClient(WAIT), "the file's subscription is closed");
    WsServer.Peer audioPeer = server.nextPeer(AUDIO_SUBSCRIBE, WAIT);
    audioPeer.sendData(conversion("CONVERTING_AUDIO"));
    audioPeer.sendData(conversion("DONE"));

    PublicGetFileResponse converted = result.get(WAIT, TimeUnit.MILLISECONDS);
    assertEquals(AUDIO_ID, converted.getId());
    assertEquals(Status.DONE, converted.getStatus());
    assertTrue(audioPeer.awaitClosedByClient(WAIT), "the conversion's subscription is closed");

    String add = server.requests(ADD_FILE).get(0).text();
    PublicOpenAPI.FILES.assertValidRequest("POST", ADD_FILE, "application/json", add);
    assertEquals(
        "{\"org_id\":\"" + TestKeys.ORG_ID + "\",\"filename\":\"Main menu greeting.mp3\",\"context\":\"AUDIO_FILE\"}",
        add);
    assertEquals(FILE_ID, server.requests(UPLOAD).get(0).header("FileID"));
    PublicOpenAPI.AUDIO.assertValidRequest("POST", CONVERT, "application/json", server.requests(CONVERT).get(0).text());
    List<String> order = server.order();
    order.removeIf(line -> line.contains("/auth/") || line.startsWith("GET /api/v1/storage/file/" + FILE_ID + "/")
        && !line.endsWith("subscribe") || false);
    int opening = order.indexOf("GET " + FILE_SUBSCRIBE);
    int upload = order.indexOf("POST " + UPLOAD);
    assertTrue(opening >= 0 && opening < upload, "followed before the upload: " + order);
    assertTrue(order.indexOf("POST " + CONVERT) > upload);
    assertTrue(order.indexOf("GET " + AUDIO_SUBSCRIBE) > order.indexOf("POST " + CONVERT));
    assertEquals("GET /api/v1/storage/file/" + AUDIO_ID, order.get(order.size() - 1));
  }

  @Test
  void aConversionAlreadyDoneIsNotFollowed() throws Exception {
    routeEverything("DONE");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    assertEquals(AUDIO_ID, result.get(WAIT, TimeUnit.MILLISECONDS).getId());
    assertTrue(server.requests(AUDIO_SUBSCRIBE).isEmpty());
  }

  @Test
  void aFileThatFailsThrowsItsStatus() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("FAILED_ANTIVIRUS"));
    FileStatusException error = (FileStatusException) failure(result);
    assertEquals("FAILED_ANTIVIRUS", error.getStatus());
    assertEquals(FILE_ID, error.getFileId());
    assertEquals(101, error.getStatusCode());
    assertEquals("File " + FILE_ID + " ended in FAILED_ANTIVIRUS: add it again", error.getMessage());
    assertTrue(server.requests(CONVERT).isEmpty());
  }

  @Test
  void aConversionThatFailsThrowsItsStatus() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    server.nextPeer(AUDIO_SUBSCRIBE, WAIT).sendData(conversion("CONVERSION_ERROR"));
    FileStatusException error = (FileStatusException) failure(result);
    assertEquals("CONVERSION_ERROR", error.getStatus());
    assertEquals(AUDIO_ID, error.getFileId());
    assertEquals(101, error.getStatusCode());
    assertEquals("The conversion of audio file " + AUDIO_ID + " ended in CONVERSION_ERROR", error.getMessage());
  }

  @Test
  void aFileFollowRefusedWith410ReadsTheFileAndGoesOn() throws Exception {
    routeEverything("DONE");
    server.refuseOpening(FILE_SUBSCRIBE, 410, "");
    server.route(FILE_SUBSCRIBE, 410, "text/plain", "");
    server.route("/api/v1/storage/file/" + FILE_ID, 200, "application/json", read(FILE_ID, "DONE"));
    assertEquals(AUDIO_ID, uploadInBackground().get(WAIT, TimeUnit.MILLISECONDS).getId());
    assertEquals(1, server.requests("/api/v1/storage/file/" + FILE_ID).size());
  }

  @Test
  void aFileFollowRefusedWith500WhileInProgressThrowsThe500() throws Exception {
    routeEverything("DONE");
    server.refuseOpening(FILE_SUBSCRIBE, 500, "");
    server.route(FILE_SUBSCRIBE, 500, "text/plain", "");
    server.route("/api/v1/storage/file/" + FILE_ID, 200, "application/json", read(FILE_ID, "WAITING_FOR_UPLOAD"));
    Throwable error = failure(uploadInBackground());
    assertSame(UBIKException.class, error.getClass());
    assertEquals(500, ((UBIKException) error).getStatusCode());
    assertTrue(server.requests(CONVERT).isEmpty());
  }

  @Test
  void aFileFollowRefusedWith500OnAFailedFileThrowsTheFilesStatus() throws Exception {
    routeEverything("DONE");
    server.refuseOpening(FILE_SUBSCRIBE, 500, "");
    server.route(FILE_SUBSCRIBE, 500, "text/plain", "");
    server.route("/api/v1/storage/file/" + FILE_ID, 200, "application/json", read(FILE_ID, "FAILED_STORAGE_UPLOAD"));
    FileStatusException error = (FileStatusException) failure(uploadInBackground());
    assertEquals("FAILED_STORAGE_UPLOAD", error.getStatus());
    assertEquals(200, error.getStatusCode());
    assertFalse(error.getRequestId().isEmpty(), "the 500's request id, to report it");
  }

  @Test
  void aConversionFollowRefusedWith500SaysItFailedOrTheServerHadAnError() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    server.refuseOpening(AUDIO_SUBSCRIBE, 500, "");
    server.route(AUDIO_SUBSCRIBE, 500, "text/plain", "");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    FileStatusException error = (FileStatusException) failure(result);
    assertEquals("", error.getStatus());
    assertEquals(500, error.getStatusCode());
    assertEquals(AUDIO_ID, error.getFileId());
    assertEquals(
        "The conversion of audio file " + AUDIO_ID + " failed, or the server had an error: send file id "
            + FILE_ID + " to client.audio().add() again",
        error.getMessage());
  }

  @Test
  void aConversionFollowRefusedWith410IsDone() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    server.refuseOpening(AUDIO_SUBSCRIBE, 410, "");
    server.route(AUDIO_SUBSCRIBE, 410, "text/plain", "");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    assertEquals(AUDIO_ID, result.get(WAIT, TimeUnit.MILLISECONDS).getId());
  }

  @Test
  void theCheckAfterTheOpeningCatchesAStatusTheSocketMissed() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    // The socket opens, but the conversion was DONE before it listened: only the GET says so.
    server.route(AUDIO_SUBSCRIBE, 410, "text/plain", "");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    WsServer.Peer audioPeer = server.nextPeer(AUDIO_SUBSCRIBE, WAIT);
    assertNotNull(audioPeer);
    // PINGs keep the socket open: only the check can end the wait.
    long end = System.currentTimeMillis() + WAIT;
    while (!result.isDone() && System.currentTimeMillis() < end) {
      audioPeer.ping("{}");
      Thread.sleep(100);
    }
    assertEquals(AUDIO_ID, result.get(WAIT, TimeUnit.MILLISECONDS).getId());
    assertEquals(1, server.openings(AUDIO_SUBSCRIBE).size(), "no reconnection");
    assertTrue(audioPeer.awaitClosedByClient(WAIT));
  }

  @Test
  void theCheckAfterAReconnectionCatchesAStatusReachedWhileDown() throws Exception {
    routeEverything("WAITING_FOR_UPLOAD");
    server.route(AUDIO_SUBSCRIBE, 400, "text/plain", "Bad Request\n");
    server.route(AUDIO_SUBSCRIBE, 410, "text/plain", "");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    filePeer.sendData(fileUpdate("DONE"));
    WsServer.Peer audioPeer = server.nextPeer(AUDIO_SUBSCRIBE, WAIT);
    Thread.sleep(200);
    assertFalse(result.isDone(), "the first check said it would open");
    audioPeer.drop();
    assertNotNull(server.nextPeer(AUDIO_SUBSCRIBE, WAIT), "reconnected");
    assertEquals(AUDIO_ID, result.get(WAIT, TimeUnit.MILLISECONDS).getId());
  }

  @Test
  void aReconnectionRefusedForGoodGivesTheStatus() throws Exception {
    routeEverything("DONE");
    server.route("/api/v1/storage/file/" + FILE_ID, 200, "application/json", read(FILE_ID, "DONE"));
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    server.refuseOpening(FILE_SUBSCRIBE, 410, "");
    server.route(FILE_SUBSCRIBE, 410, "text/plain", "");
    filePeer.drop();
    assertEquals(AUDIO_ID, result.get(WAIT, TimeUnit.MILLISECONDS).getId());
  }

  @Test
  void aFailedUploadClosesTheSubscriptionAndThrows() throws Exception {
    server.route(UPLOAD, 413, "text/plain", "Too large\n");
    routeEverything("DONE");
    CompletableFuture<PublicGetFileResponse> result = uploadInBackground();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    Throwable error = failure(result);
    assertEquals(413, ((UBIKException) error).getStatusCode());
    assertTrue(filePeer.awaitClosedByClient(WAIT));
    assertTrue(server.requests(CONVERT).isEmpty());
  }

  @Test
  void theTimeoutNamesTheStepAndClosesEverything() throws Exception {
    routeEverything("DONE");
    AtomicBoolean flagLeft = new AtomicBoolean();
    AtomicReference<Throwable> thrown = new AtomicReference<>();
    Thread thread =
        new Thread(() -> {
          try {
            client.audio().upload(CONTENT, "a.mp3", Duration.ofMillis(1500));
          } catch (Throwable e) {
            thrown.set(e);
          }
          flagLeft.set(Thread.currentThread().isInterrupted());
        });
    thread.start();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    thread.join(WAIT);
    assertTrue(thrown.get() instanceof ConnectionException, String.valueOf(thrown.get()));
    assertEquals(
        "client.audio().upload() timed out after 1500 ms, waiting for file " + FILE_ID + " to be scanned and stored",
        thrown.get().getMessage());
    assertFalse(flagLeft.get(), "the timeout's interrupt is not left on the thread");
    assertTrue(filePeer.awaitClosedByClient(WAIT));
  }

  @Test
  void anInterruptStopsTheUploadAndKeepsTheFlag() throws Exception {
    routeEverything("DONE");
    AtomicBoolean flagKept = new AtomicBoolean();
    AtomicReference<Throwable> thrown = new AtomicReference<>();
    Thread thread =
        new Thread(() -> {
          try {
            client.audio().upload(CONTENT, "a.mp3");
          } catch (Throwable e) {
            thrown.set(e);
          }
          flagKept.set(Thread.currentThread().isInterrupted());
        });
    thread.start();
    WsServer.Peer filePeer = server.nextPeer(FILE_SUBSCRIBE, WAIT);
    awaitRequest(UPLOAD);
    Thread.sleep(100);
    thread.interrupt();
    thread.join(WAIT);
    assertSame(UBIKException.class, thrown.get().getClass(), String.valueOf(thrown.get()));
    assertTrue(flagKept.get());
    assertTrue(filePeer.awaitClosedByClient(WAIT));
  }

  @Test
  void anEmptyFilenameTimeoutOrContentOverTheLimitIsRefusedBeforeAnythingIsSent() {
    assertThrows(IllegalArgumentException.class, () -> client.audio().upload(CONTENT, " \u0007 "));
    assertThrows(IllegalArgumentException.class, () -> client.audio().upload(CONTENT, "a.mp3", Duration.ZERO));
    assertThrows(IllegalArgumentException.class, () -> client.audio().upload(CONTENT, "a.mp3", Duration.ofSeconds(-1)));
    assertThrows(NullPointerException.class, () -> client.audio().upload(null, "a.mp3"));
    assertThrows(NullPointerException.class, () -> client.audio().upload(CONTENT, null));
    assertThrows(NullPointerException.class, () -> client.audio().upload(CONTENT, "a.mp3", null));
    assertThrows(IllegalArgumentException.class,
        () -> client.audio().upload(new byte[io.ubik.storage.FileStorage.UPLOAD_LIMIT_BYTES], "a.mp3"));
    assertTrue(server.order().isEmpty());
    assertEquals(Duration.ofHours(1), AudioFiles.DEFAULT_UPLOAD_TIMEOUT);
  }
}
