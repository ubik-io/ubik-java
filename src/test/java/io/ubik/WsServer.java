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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A test server for routes and websockets on one port, as the client needs:
 * its token endpoint, its API calls and its websockets share one host. The
 * JDK's HttpServer can't answer a websocket opening with 101, so this one is
 * written on a ServerSocket: HTTP/1.1 with keep-alive, and RFC 6455 frames.
 * Loopback only, on a port the system assigns.
 */
final class WsServer implements AutoCloseable {

  /** A request as received: decoded path, raw query, lower-case header names. */
  static final class Request {
    final String method;
    final String path;
    final String rawPath;
    final String query;
    final Map<String, String> headers;
    final byte[] body;

    Request(String method, String path, String rawPath, String query, Map<String, String> headers, byte[] body) {
      this.method = method;
      this.path = path;
      this.rawPath = rawPath;
      this.query = query;
      this.headers = headers;
      this.body = body;
    }

    String header(String name) {
      return headers.get(name.toLowerCase(Locale.ROOT));
    }

    String text() {
      return new String(body, StandardCharsets.UTF_8);
    }
  }

  private static final class Response {
    final int status;
    final String contentType;
    final byte[] body;

    Response(int status, String contentType, String body) {
      this.status = status;
      this.contentType = contentType;
      this.body = body.getBytes(StandardCharsets.UTF_8);
    }
  }

  /** What an opening of a websocket path gets. */
  private static final class Opening {
    final Response refusal; // null: accepted
    final boolean hang;
    final long delayMillis;

    Opening(Response refusal, boolean hang) {
      this(refusal, hang, 0);
    }

    Opening(Response refusal, boolean hang, long delayMillis) {
      this.refusal = refusal;
      this.hang = hang;
      this.delayMillis = delayMillis;
    }
  }

  /** An open websocket, as the server sees it. */
  static final class Peer {
    private final Socket socket;
    private final OutputStream out;
    final Request opening;
    final BlockingQueue<String> received = new LinkedBlockingQueue<>();
    private volatile boolean closedByClient;
    private final Object closedLock = new Object();

    Peer(Socket socket, Request opening) throws IOException {
      this.socket = socket;
      this.out = socket.getOutputStream();
      this.opening = opening;
    }

    /** Sends a text message. */
    void send(String text) throws IOException {
      frame(0x81, text.getBytes(StandardCharsets.UTF_8));
    }

    /** Sends a text message in two frames. */
    void sendInParts(String first, String second) throws IOException {
      frame(0x01, first.getBytes(StandardCharsets.UTF_8));
      frame(0x80, second.getBytes(StandardCharsets.UTF_8));
    }

    /** Sends a DATA message holding this JSON. */
    void sendData(String json) throws IOException {
      send(message("DATA", json));
    }

    /** Sends a PING message holding this JSON. */
    void ping(String json) throws IOException {
      send(message("PING", json));
    }

    /** The next message the client sent, or null after the timeout. */
    String nextReceived(long millis) throws InterruptedException {
      return received.poll(millis, TimeUnit.MILLISECONDS);
    }

    /** Closes normally: a close frame, then the connection. */
    void close() throws IOException {
      try {
        frame(0x88, new byte[] {0x03, (byte) 0xE8});
      } finally {
        socket.close();
      }
    }

    /** Drops the connection, with no close frame. */
    void drop() throws IOException {
      socket.close();
    }

    /** True once the client closed it (a close frame or the connection), within the timeout. */
    boolean awaitClosedByClient(long millis) throws InterruptedException {
      long end = System.currentTimeMillis() + millis;
      synchronized (closedLock) {
        while (!closedByClient) {
          long left = end - System.currentTimeMillis();
          if (left <= 0) {
            return false;
          }
          closedLock.wait(left);
        }
      }
      return true;
    }

    private void closedByClient() {
      synchronized (closedLock) {
        closedByClient = true;
        closedLock.notifyAll();
      }
    }

    private synchronized void frame(int first, byte[] payload) throws IOException {
      ByteArrayOutputStream frame = new ByteArrayOutputStream();
      frame.write(first);
      if (payload.length < 126) {
        frame.write(payload.length);
      } else if (payload.length < 65536) {
        frame.write(126);
        frame.write(payload.length >> 8);
        frame.write(payload.length & 0xFF);
      } else {
        frame.write(127);
        for (int i = 7; i >= 0; i--) {
          frame.write((int) (((long) payload.length) >> (8 * i)) & 0xFF);
        }
      }
      frame.write(payload);
      out.write(frame.toByteArray());
      out.flush();
    }
  }

  static String message(String type, String json) {
    return "{\"type\":\""
        + type
        + "\",\"data_base64\":\""
        + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8))
        + "\"}";
  }

  private final ServerSocket server;
  private final Map<String, Deque<Response>> routes = new HashMap<>();
  private final Map<String, Deque<Opening>> openings = new HashMap<>();
  private final Map<String, BlockingQueue<Peer>> peers = new HashMap<>();
  private final List<Request> requests = new ArrayList<>();
  private final List<Socket> sockets = new ArrayList<>();
  private final Map<String, Long> delays = new HashMap<>();

  WsServer() throws IOException {
    server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    Thread acceptor = new Thread(this::accept, "ws-server");
    acceptor.setDaemon(true);
    acceptor.start();
  }

  String host() {
    return "http://" + server.getInetAddress().getHostAddress() + ":" + server.getLocalPort();
  }

  /** The answer to a plain request on this path; a path's last answer repeats. */
  synchronized void route(String path, int status, String contentType, String body) {
    routes.computeIfAbsent(path, k -> new ArrayDeque<>()).add(new Response(status, contentType, body));
  }

  /** Every plain answer on this path comes this late. */
  synchronized void delay(String path, long millis) {
    delays.put(path, millis);
  }

  /** The next opening of this path is refused with this status. */
  synchronized void refuseOpening(String path, int status, String body) {
    openings.computeIfAbsent(path, k -> new ArrayDeque<>()).add(new Opening(new Response(status, "text/plain", body), false));
  }

  /** The next opening of this path gets no answer. */
  synchronized void hangOpening(String path) {
    openings.computeIfAbsent(path, k -> new ArrayDeque<>()).add(new Opening(null, true));
  }

  /** The next opening of this path is accepted this late. */
  synchronized void slowOpening(String path, long millis) {
    openings.computeIfAbsent(path, k -> new ArrayDeque<>()).add(new Opening(null, false, millis));
  }

  /** The next websocket opened on this path, or null after the timeout. */
  Peer nextPeer(String path, long millis) throws InterruptedException {
    return peersOf(path).poll(millis, TimeUnit.MILLISECONDS);
  }

  private synchronized BlockingQueue<Peer> peersOf(String path) {
    return peers.computeIfAbsent(path, k -> new LinkedBlockingQueue<>());
  }

  /** The requests to this path, websocket openings included. */
  synchronized List<Request> requests(String path) {
    List<Request> out = new ArrayList<>();
    for (Request request : requests) {
      if (request.path.equals(path)) {
        out.add(request);
      }
    }
    return out;
  }

  /** Every request's path, in the order received. */
  synchronized List<String> order() {
    List<String> out = new ArrayList<>();
    for (Request request : requests) {
      out.add(request.method + " " + request.path);
    }
    return out;
  }

  /** The websocket openings of this path. */
  synchronized List<Request> openings(String path) {
    List<Request> out = new ArrayList<>();
    for (Request request : requests(path)) {
      if ("websocket".equalsIgnoreCase(request.header("upgrade"))) {
        out.add(request);
      }
    }
    return out;
  }

  @Override
  public synchronized void close() {
    try {
      server.close();
    } catch (IOException ignored) {
      // Closing.
    }
    for (Socket socket : sockets) {
      try {
        socket.close();
      } catch (IOException ignored) {
        // Closing.
      }
    }
  }

  private void accept() {
    while (!server.isClosed()) {
      Socket socket;
      try {
        socket = server.accept();
      } catch (IOException e) {
        return;
      }
      synchronized (this) {
        sockets.add(socket);
      }
      Thread thread = new Thread(() -> serve(socket), "ws-connection");
      thread.setDaemon(true);
      thread.start();
    }
  }

  private void serve(Socket socket) {
    try (Socket s = socket) {
      InputStream in = s.getInputStream();
      OutputStream out = s.getOutputStream();
      while (true) {
        Request request = readRequest(in);
        if (request == null) {
          return;
        }
        synchronized (this) {
          requests.add(request);
        }
        if ("websocket".equalsIgnoreCase(request.header("upgrade"))) {
          Opening opening;
          synchronized (this) {
            Deque<Opening> queue = openings.get(request.path);
            opening = queue == null ? null : queue.poll();
          }
          if (opening != null && opening.hang) {
            // No answer: read until the client gives up.
            while (in.read() != -1) {
              // Discarded.
            }
            return;
          }
          if (opening != null && opening.refusal != null) {
            write(out, opening.refusal, true);
            return;
          }
          if (opening != null && opening.delayMillis > 0) {
            try {
              Thread.sleep(opening.delayMillis);
            } catch (InterruptedException e) {
              return;
            }
          }
          handshake(out, request);
          Peer peer = new Peer(s, request);
          peersOf(request.path).add(peer);
          readFrames(in, peer);
          return;
        }
        Response response;
        synchronized (this) {
          Deque<Response> queue = routes.get(request.path);
          if (queue != null && !queue.isEmpty()) {
            response = queue.size() > 1 ? queue.poll() : queue.peek();
          } else if (openings.containsKey(request.path) || peers.containsKey(request.path)
              || request.path.endsWith("/subscribe")) {
            // A websocket route's answer to a request that isn't an opening.
            response = new Response(400, "text/plain", "Bad Request\n");
          } else {
            response = new Response(200, "application/json", "{}");
          }
        }
        Long delay;
        synchronized (this) {
          delay = delays.get(request.path);
        }
        if (delay != null) {
          try {
            Thread.sleep(delay);
          } catch (InterruptedException e) {
            return;
          }
        }
        write(out, response, false);
      }
    } catch (IOException ignored) {
      // The connection ended.
    }
  }

  private static void handshake(OutputStream out, Request request) throws IOException {
    String accept;
    try {
      accept =
          Base64.getEncoder()
              .encodeToString(
                  MessageDigest.getInstance("SHA-1")
                      .digest(
                          (request.header("sec-websocket-key") + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11")
                              .getBytes(StandardCharsets.US_ASCII)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
    out.write(
        ("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: "
                + accept
                + "\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
    out.flush();
  }

  /** Reads the client's frames: text messages go to the peer; a close ends it. */
  private static void readFrames(InputStream in, Peer peer) {
    ByteArrayOutputStream message = new ByteArrayOutputStream();
    try {
      while (true) {
        int b0 = in.read();
        int b1 = in.read();
        if (b0 < 0 || b1 < 0) {
          break;
        }
        long length = b1 & 0x7F;
        if (length == 126) {
          length = (in.read() << 8) | in.read();
        } else if (length == 127) {
          length = 0;
          for (int i = 0; i < 8; i++) {
            length = (length << 8) | in.read();
          }
        }
        byte[] mask = (b1 & 0x80) != 0 ? in.readNBytes(4) : new byte[4];
        byte[] payload = in.readNBytes((int) length);
        for (int i = 0; i < payload.length; i++) {
          payload[i] ^= mask[i % 4];
        }
        int opcode = b0 & 0x0F;
        if (opcode == 0x8) {
          break;
        }
        if (opcode == 0x1 || opcode == 0x0) {
          message.write(payload);
          if ((b0 & 0x80) != 0) {
            peer.received.add(new String(message.toByteArray(), StandardCharsets.UTF_8));
            message.reset();
          }
        }
      }
    } catch (IOException ignored) {
      // The connection ended.
    }
    peer.closedByClient();
  }

  private static void write(OutputStream out, Response response, boolean close) throws IOException {
    out.write(
        ("HTTP/1.1 "
                + response.status
                + " X\r\nContent-Type: "
                + response.contentType
                + "\r\nContent-Length: "
                + response.body.length
                + (close ? "\r\nConnection: close" : "")
                + "\r\n\r\n")
            .getBytes(StandardCharsets.US_ASCII));
    out.write(response.body);
    out.flush();
  }

  private static Request readRequest(InputStream in) throws IOException {
    String line = readLine(in);
    while (line != null && line.isEmpty()) {
      line = readLine(in);
    }
    if (line == null) {
      return null;
    }
    String[] parts = line.split(" ");
    Map<String, String> headers = new HashMap<>();
    for (String header = readLine(in); header != null && !header.isEmpty(); header = readLine(in)) {
      int colon = header.indexOf(':');
      headers.put(header.substring(0, colon).trim().toLowerCase(Locale.ROOT), header.substring(colon + 1).trim());
    }
    String target = parts[1];
    int question = target.indexOf('?');
    String rawPath = question < 0 ? target : target.substring(0, question);
    String query = question < 0 ? null : target.substring(question + 1);
    String length = headers.get("content-length");
    byte[] body = length == null ? new byte[0] : in.readNBytes(Integer.parseInt(length));
    return new Request(
        parts[0],
        URLDecoder.decode(rawPath.replace("+", "%2B"), StandardCharsets.UTF_8),
        rawPath,
        query,
        headers,
        body);
  }

  private static String readLine(InputStream in) throws IOException {
    ByteArrayOutputStream line = new ByteArrayOutputStream();
    int b;
    while ((b = in.read()) != -1) {
      if (b == '\n') {
        byte[] bytes = line.toByteArray();
        int end = bytes.length > 0 && bytes[bytes.length - 1] == '\r' ? bytes.length - 1 : bytes.length;
        return new String(bytes, 0, end, StandardCharsets.ISO_8859_1);
      }
      line.write(b);
    }
    return line.size() == 0 ? null : line.toString(StandardCharsets.ISO_8859_1.name());
  }
}
