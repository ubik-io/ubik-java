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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.ubik.internal.ApiRequest;
import io.ubik.internal.TokenSource;
import io.ubik.internal.Transport;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.http.HttpClient;
import java.net.http.HttpRequest.BodyPublishers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * What every service relies on: each kind of request arrives as asked, and
 * each failure becomes the right exception, with the id support searches by,
 * within the timeout. A server that stops in the middle of an answer must
 * never block the app's thread or leave a cut file that looks complete.
 */
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class TransportTest {

  private static final String SCOPE = "login:org:rw";
  private static final Duration SHORT = Duration.ofMillis(400);

  private final List<String> invalidated = new ArrayList<>();
  private StubServer server;
  private Transport transport;

  @BeforeEach
  void setUp() throws Exception {
    server = new StubServer();
    transport = newTransport(server.host(), Duration.ofSeconds(20));
  }

  @AfterEach
  void tearDown() {
    server.close();
  }

  private TokenSource tokens() {
    return new TokenSource() {
          @Override
          public String getAccessToken(String scope) {
            return "token-" + invalidated.size();
          }

          @Override
          public void invalidate(String scope) {
            invalidated.add(scope);
          }
        };
  }

  private Transport newTransport(String host, Duration timeout) {
    return new Transport(
        HttpClient.newHttpClient(), host, TestKeys.ORG_ID, tokens(), "ubik-java/test", timeout);
  }

  @Test
  void eachMethodArrivesWithItsBody() {
    for (String method : new String[] {"GET", "DELETE"}) {
      transport.send(ApiRequest.of(method, "/a", SCOPE)).check();
    }
    for (String method : new String[] {"POST", "PUT", "PATCH"}) {
      transport.send(ApiRequest.of(method, "/a", SCOPE).json("{\"name\":\"Réception\"}")).check();
    }
    List<StubServer.Request> requests = server.requests("/a");
    List<String> methods = new ArrayList<>();
    for (StubServer.Request request : requests) {
      methods.add(request.method);
      boolean hasBody = methods.size() > 2;
      assertEquals(hasBody ? "{\"name\":\"Réception\"}" : "", request.body, request.method);
      assertEquals(hasBody ? "application/json" : null, request.contentType, request.method);
      assertEquals("Bearer token-0", request.authorization);
      assertEquals("ubik-java/test", request.userAgent);
    }
    assertEquals(List.of("GET", "DELETE", "POST", "PUT", "PATCH"), methods);
  }

  @Test
  void queryValuesAndIdsAreEncoded() {
    transport
        .send(
            ApiRequest.of("GET", "/a/" + ApiRequest.segment("x/y z+é", "id"), SCOPE)
                .query("q", "Réception & co")
                .query("org_id", "o+1"))
        .check();
    StubServer.Request request = server.requests().get(0);
    assertEquals("/a/x/y z+é", request.path);
    assertEquals("q=R%C3%A9ception%20%26%20co&org_id=o%2B1", request.query);
  }

  @Test
  void otherContentIsSentAsItIsAlsoAfterARefusedToken() {
    server.route("/upload", 401, "text/plain", "expired");
    server.route("/upload", 200, "application/json", "");
    transport
        .send(
            ApiRequest.of("POST", "/upload", SCOPE)
                .content("audio/mpeg", BodyPublishers.ofByteArray("sound".getBytes(StandardCharsets.UTF_8))))
        .check();
    List<StubServer.Request> requests = server.requests("/upload");
    assertEquals(2, requests.size());
    for (StubServer.Request request : requests) {
      assertEquals("audio/mpeg", request.contentType);
      assertEquals("sound", request.body);
    }
  }

  @Test
  void any2xxIsASuccess() {
    for (int status : new int[] {200, 201, 202, 204}) {
      server.route("/s" + status, status, "application/json", "");
      transport.send(ApiRequest.of("DELETE", "/s" + status, SCOPE)).check();
    }
    server.route("/s302", 302, "text/plain", "");
    UBIKException e =
        assertThrows(
            UBIKException.class, () -> transport.send(ApiRequest.of("GET", "/s302", SCOPE)).check());
    assertEquals(302, e.getStatusCode());
  }

  @Test
  void manyEmptyAnswersInARowKeepTheConnectionUsable() {
    // Guards the stub server, which the other tests rely on: on Java 11 an empty answer whose
    // body stream was also closed ended the exchange twice, and a later call on the same pooled
    // connection could get no answer ("header parser received no bytes").
    server.route("/empty", 200, "application/json", "");
    for (int i = 0; i < 500; i++) {
      transport.send(ApiRequest.of("DELETE", "/empty", SCOPE)).check();
    }
    assertEquals(500, server.requests("/empty").size());
  }

  @Test
  void eachCallHasItsOwnIdKeptAcrossTheRetry() {
    server.route("/a", 401, "text/plain", "expired");
    UBIKException e =
        assertThrows(UBIKException.class, () -> transport.send(ApiRequest.of("GET", "/a", SCOPE)).check());
    assertEquals(401, e.getStatusCode());
    List<StubServer.Request> requests = server.requests("/a");
    assertEquals(2, requests.size());
    assertEquals("Bearer token-0", requests.get(0).authorization);
    assertEquals("Bearer token-1", requests.get(1).authorization);
    assertEquals(Collections.singletonList(SCOPE), invalidated);
    assertNotNull(UUID.fromString(e.getRequestId()));
    assertEquals(e.getRequestId(), requests.get(0).requestId);
    assertEquals(e.getRequestId(), requests.get(1).requestId);

    transport.send(ApiRequest.of("GET", "/b", SCOPE)).check();
    assertNotEquals(e.getRequestId(), server.requests("/b").get(0).requestId);
  }

  @Test
  void anAnswerThatIsntTheJsonExpectedHasTheRequestId() {
    server.route("/bad", 200, "application/json", "<html>");
    server.route("/empty", 200, "application/json", "");
    for (String path : new String[] {"/bad", "/empty"}) {
      UBIKException e =
          assertThrows(
              UBIKException.class,
              () -> transport.send(ApiRequest.of("GET", path, SCOPE)).check().parse(java.util.Map.class));
      assertEquals(server.requests(path).get(0).requestId, e.getRequestId());
      assertEquals(200, e.getStatusCode());
    }
  }

  @Test
  void aFileAnswerIsWrittenWithoutClosingTheStream() {
    byte[] file = new byte[200_000];
    for (int i = 0; i < file.length; i++) {
      file[i] = (byte) (i * 31);
    }
    server.route("/file", 401, "text/plain", "expired");
    server.route("/file", 200, "audio/wav", file);
    AtomicReference<Boolean> closed = new AtomicReference<>(false);
    ByteArrayOutputStream out =
        new ByteArrayOutputStream() {
          @Override
          public void close() {
            closed.set(true);
          }
        };
    transport.sendForFile(ApiRequest.of("GET", "/file", SCOPE), out);
    assertArrayEquals(file, out.toByteArray());
    assertFalse(closed.get());
    assertEquals(2, server.requests("/file").size());
  }

  @Test
  void aRefusedFileWritesNothing() {
    server.route("/file", 404, "text/plain", "no such audio");
    server.route("/twice", 401, "text/plain", "expired");
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    NotFoundException e404 =
        assertThrows(
            NotFoundException.class,
            () -> transport.sendForFile(ApiRequest.of("GET", "/file", SCOPE), out));
    assertEquals("HTTP 404: no such audio", e404.getMessage());
    assertEquals(server.requests("/file").get(0).requestId, e404.getRequestId());
    UBIKException e401 =
        assertThrows(
            UBIKException.class,
            () -> transport.sendForFile(ApiRequest.of("GET", "/twice", SCOPE), out));
    assertEquals(401, e401.getStatusCode());
    assertEquals(2, server.requests("/twice").size());
    assertEquals(0, out.size());
  }

  @Test
  void aFailureToWriteTheFileIsntAConnectionFailure() {
    server.route("/file", 200, "audio/wav", "sound");
    OutputStream full =
        new OutputStream() {
          @Override
          public void write(int b) throws IOException {
            throw new IOException("disk full");
          }
        };
    UBIKException download =
        assertThrows(UBIKException.class, () -> transport.download(server.host() + "/file", full));
    UBIKException file =
        assertThrows(
            UBIKException.class,
            () -> transport.sendForFile(ApiRequest.of("GET", "/file", SCOPE), full));
    for (UBIKException e : new UBIKException[] {download, file}) {
      assertFalse(e instanceof ConnectionException);
      assertEquals("Writing the file failed: disk full", e.getMessage());
      assertEquals(0, e.getStatusCode());
    }
  }

  @Test
  void noServerIsAConnectionException() throws Exception {
    int port;
    try (ServerSocket free = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      port = free.getLocalPort();
    }
    Transport gone = newTransport("http://127.0.0.1:" + port, Duration.ofSeconds(5));
    ConnectionException call =
        assertThrows(ConnectionException.class, () -> gone.send(ApiRequest.of("GET", "/a", SCOPE)));
    assertEquals(0, call.getStatusCode());
    assertFalse(call.getRequestId().isEmpty());
    assertFalse(call.getMessage().contains("null"), call.getMessage());
    ConnectionException download =
        assertThrows(
            ConnectionException.class,
            () -> gone.download("http://127.0.0.1:" + port + "/f", new ByteArrayOutputStream()));
    assertEquals("", download.getRequestId());
  }

  @Test
  void aProxyThatAsksForALoginIsARefusal() throws Exception {
    try (RawServer proxy =
        new RawServer(
            "HTTP/1.1 407 Proxy Authentication Required\r\nProxy-Authenticate: Basic realm=\"x\"\r\n"
                + "Content-Length: 0\r\n\r\n")) {
      HttpClient client =
          HttpClient.newBuilder()
              .proxy(ProxySelector.of(new InetSocketAddress("127.0.0.1", proxy.port())))
              .build();
      Transport transport =
          new Transport(
              client, "https://ubik.example", TestKeys.ORG_ID, tokens(), "x", Duration.ofSeconds(20));
      UBIKException e =
          assertThrows(
              UBIKException.class,
              () -> transport.send(ApiRequest.of("GET", "/a", SCOPE)).check());
      assertEquals(407, e.getStatusCode());
    }
  }

  @Test
  void aServerThatNeverAnswersEndsAtTheTimeout() throws Exception {
    try (RawServer silent = new RawServer("")) {
      assertEndsAtTheTimeout(silent);
    }
  }

  @Test
  void aBodyThatStallsEndsAtTheTimeout() throws Exception {
    try (RawServer stalled =
        new RawServer("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: 100\r\n\r\n{\"id\":")) {
      assertEndsAtTheTimeout(stalled);
    }
  }

  @Test
  void aRefusalWhoseBodyStallsEndsAtTheTimeout() throws Exception {
    try (RawServer stalled = new RawServer("HTTP/1.1 500 Error\r\nContent-Length: 100\r\n\r\noops")) {
      assertEndsAtTheTimeout(stalled);
    }
  }

  private void assertEndsAtTheTimeout(RawServer raw) {
    Transport quick = newTransport(raw.host(), SHORT);
    assertTimeoutPreemptively(
        Duration.ofSeconds(10),
        () -> {
          ConnectionException call =
              assertThrows(
                  ConnectionException.class, () -> quick.send(ApiRequest.of("GET", "/a", SCOPE)));
          assertFalse(call.getRequestId().isEmpty());
          assertThrows(
              ConnectionException.class,
              () ->
                  quick.sendForFile(
                      ApiRequest.of("GET", "/a", SCOPE).timeout(SHORT), new ByteArrayOutputStream()));
        });
  }

  @Test
  void aFileCutInTheMiddleIsAConnectionException() throws Exception {
    try (RawServer cut = new RawServer("HTTP/1.1 200 OK\r\nContent-Length: 100\r\n\r\nhalf", true)) {
      Transport client = newTransport(cut.host(), Duration.ofSeconds(5));
      assertThrows(
          ConnectionException.class,
          () -> client.download(cut.host() + "/f", new ByteArrayOutputStream()));
      assertThrows(
          ConnectionException.class, () -> client.send(ApiRequest.of("GET", "/a", SCOPE)));
    }
  }

  @Test
  void anInterruptStopsEachKindOfCall() throws Exception {
    try (RawServer stalled = new RawServer("HTTP/1.1 200 OK\r\nContent-Length: 100\r\n\r\nhalf")) {
      Transport client = newTransport(stalled.host(), Duration.ofSeconds(30));
      assertInterruptible(stalled, () -> client.send(ApiRequest.of("GET", "/a", SCOPE)));
      assertInterruptible(
          stalled,
          () -> client.sendForFile(ApiRequest.of("GET", "/a", SCOPE), new ByteArrayOutputStream()));
      assertInterruptible(
          stalled, () -> client.download(stalled.host() + "/f", new ByteArrayOutputStream()));
    }
  }

  /** The call ends at once, isn't a ConnectionException, and the thread stays interrupted. */
  private static void assertInterruptible(RawServer stalled, Runnable call) throws Exception {
    AtomicReference<Throwable> thrown = new AtomicReference<>();
    AtomicReference<Boolean> interrupted = new AtomicReference<>();
    int before = stalled.answered.get();
    Thread thread =
        new Thread(
            () -> {
              try {
                call.run();
              } catch (Throwable e) {
                thrown.set(e);
                interrupted.set(Thread.currentThread().isInterrupted());
              }
            });
    thread.start();
    while (stalled.answered.get() == before) {
      Thread.sleep(5);
    }
    Thread.sleep(200); // Lets the call reach the body: an earlier interrupt must pass too.
    thread.interrupt();
    thread.join(10_000);
    assertFalse(thread.isAlive());
    assertTrue(thrown.get() instanceof UBIKException, String.valueOf(thrown.get()));
    assertFalse(thrown.get() instanceof ConnectionException);
    assertEquals(Boolean.TRUE, interrupted.get());
  }

  @Test
  void aStalledConnectionIsClosed() throws Exception {
    try (RawServer stalled = new RawServer("HTTP/1.1 200 OK\r\nContent-Length: 100\r\n\r\nhalf")) {
      Transport quick = newTransport(stalled.host(), SHORT);
      assertThrows(
          ConnectionException.class, () -> quick.send(ApiRequest.of("GET", "/a", SCOPE)));
      Socket socket = stalled.open.get(0);
      socket.setSoTimeout(10_000);
      int end;
      try {
        end = socket.getInputStream().read();
      } catch (java.net.SocketException e) {
        end = -1; // reset: closed too
      }
      assertEquals(-1, end);
    }
  }

  @Test
  void aSlowWriterDoesntUseUpTheTimeout() {
    server.route("/file", 200, "audio/wav", new byte[100_000]);
    AtomicReference<Integer> size = new AtomicReference<>(0);
    OutputStream slow =
        new OutputStream() {
          @Override
          public void write(int b) {
            throw new AssertionError("written in pieces");
          }

          @Override
          public void write(byte[] bytes, int offset, int length) throws IOException {
            if (size.get() == 0) {
              try {
                Thread.sleep(1500);
              } catch (InterruptedException e) {
                throw new IOException(e);
              }
            }
            size.set(size.get() + length);
          }
        };
    transport.sendForFile(ApiRequest.of("GET", "/file", SCOPE).timeout(Duration.ofSeconds(1)), slow);
    assertEquals(100_000, size.get());
  }

  /** Answers each connection with these bytes, then goes silent, or closes it. */
  private static final class RawServer implements AutoCloseable {
    private final ServerSocket socket = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    private final List<Socket> open = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger answered = new AtomicInteger();

    RawServer(String answer) throws IOException {
      this(answer, false);
    }

    RawServer(String answer, boolean close) throws IOException {
      Thread thread =
          new Thread(
              () -> {
                try {
                  while (true) {
                    Socket client = socket.accept();
                    open.add(client);
                    InputStream in = client.getInputStream();
                    String head = "";
                    while (!head.endsWith("\r\n\r\n")) {
                      int b = in.read();
                      if (b < 0) {
                        break;
                      }
                      head += (char) b;
                    }
                    client.getOutputStream().write(answer.getBytes(StandardCharsets.UTF_8));
                    client.getOutputStream().flush();
                    answered.incrementAndGet();
                    if (close) {
                      client.close();
                    }
                  }
                } catch (IOException e) {
                  // The test closed the server.
                }
              });
      thread.setDaemon(true);
      thread.start();
    }

    int port() {
      return socket.getLocalPort();
    }

    String host() {
      return "http://" + socket.getInetAddress().getHostAddress() + ":" + socket.getLocalPort();
    }

    @Override
    public void close() throws IOException {
      socket.close();
      for (Socket client : new ArrayList<>(open)) {
        client.close();
      }
    }
  }
}
