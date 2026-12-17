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

package io.ubik.internal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Sends requests with a timeout that covers the whole answer: on Java 11 to
 * 25, the JDK's own stops once the headers are in, so a body that stalls would
 * block forever.
 * Internal: not part of this library's API.
 */
public final class Http {

  private Http() {}

  /**
   * Sends a request and returns once the headers are in. What is left of the
   * timeout is for waiting for the body.
   *
   * @throws IOException when no answer came within the timeout
   */
  public static Answer send(HttpClient client, HttpRequest.Builder request, Duration timeout)
      throws IOException, InterruptedException {
    long start = System.nanoTime();
    Bodies bodies = new Bodies();
    HttpResponse<Body> response;
    try {
      response = client.send(request.timeout(timeout).build(), bodies);
    } catch (IOException | InterruptedException | RuntimeException e) {
      bodies.close();
      throw e;
    }
    // The JDK gives no body when a proxy refuses the connection with a 407.
    Body body = response.body() == null ? Body.empty() : response.body();
    return new Answer(
        response.statusCode(),
        body,
        contentLength(response),
        timeout,
        timeout.toNanos() - (System.nanoTime() - start));
  }

  /** What went wrong, for a message: some of the JDK's exceptions have no text. */
  public static String describe(Throwable e) {
    return e.getMessage() == null ? e.toString() : e.getMessage();
  }

  /** The length a success announces, or -1. */
  private static long contentLength(HttpResponse<?> response) {
    if (response.statusCode() < 200 || response.statusCode() > 299) {
      return -1;
    }
    try {
      return response.headers().firstValueAsLong("Content-Length").orElse(-1);
    } catch (NumberFormatException e) {
      return -1;
    }
  }

  /** An answer whose body is read as it comes, by one thread. Close it. */
  public static final class Answer implements AutoCloseable {
    private final int statusCode;
    private final Body body;
    private final long contentLength;
    private final Duration timeout;
    private long nanosLeft;
    private long received;

    private Answer(
        int statusCode, Body body, long contentLength, Duration timeout, long nanosLeft) {
      this.statusCode = statusCode;
      this.body = body;
      this.contentLength = contentLength;
      this.timeout = timeout;
      this.nanosLeft = nanosLeft;
    }

    public int statusCode() {
      return statusCode;
    }

    /**
     * The next bytes of the body, or null at its end. On Java 11 to 25, only
     * the time spent waiting here counts toward the timeout, not what the
     * caller does with the bytes.
     *
     * @throws IOException when the body is cut, or doesn't come within the timeout
     */
    public byte[] read() throws IOException, InterruptedException {
      long start = System.nanoTime();
      ByteBuffer buffer = body.next(Math.max(0, nanosLeft));
      nanosLeft -= System.nanoTime() - start;
      if (buffer == null) {
        if (body.ended) {
          // Over HTTP/2, the JDK doesn't check this itself.
          if (received < contentLength) {
            throw new IOException(
                "the answer was cut: " + received + " bytes of " + contentLength);
          }
          return null;
        }
        throw new HttpTimeoutException("no complete answer within " + timeout.toMillis() + " ms");
      }
      byte[] bytes = new byte[buffer.remaining()];
      buffer.get(bytes);
      received += bytes.length;
      return bytes;
    }

    /** The whole body, as UTF-8 text. */
    public String readText() throws IOException, InterruptedException {
      ByteArrayOutputStream text = new ByteArrayOutputStream();
      for (byte[] bytes = read(); bytes != null; bytes = read()) {
        text.write(bytes);
      }
      return text.toString(StandardCharsets.UTF_8);
    }

    /** Frees the connection when the body wasn't read to its end. */
    @Override
    public void close() {
      body.close();
    }
  }

  /**
   * Makes the body of each answer. Closed when the call fails: on Java 11, an
   * answer can still come after the calling thread was interrupted, and nobody
   * would read it or free its connection.
   */
  private static final class Bodies implements HttpResponse.BodyHandler<Body> {
    private Body last;
    private boolean closed;

    @Override
    public synchronized Body apply(HttpResponse.ResponseInfo info) {
      last = new Body();
      if (closed) {
        last.close();
      }
      return last;
    }

    synchronized void close() {
      closed = true;
      if (last != null) {
        last.close();
      }
    }
  }

  /** Hands the body to the thread that reads it, one piece at a time. */
  private static final class Body implements BodySubscriber<Body> {
    private static final Object END = new Object();

    /** Lists of buffers, then END or the Throwable that cut the body. */
    private final BlockingQueue<Object> received = new LinkedBlockingQueue<>();

    private Iterator<ByteBuffer> buffers = Collections.emptyIterator();
    private Flow.Subscription subscription;
    private boolean closed;

    /** Set by the reading thread once it has the whole body. */
    private boolean ended;

    static Body empty() {
      Body body = new Body();
      body.ended = true;
      return body;
    }

    /** The next buffer; null at the end of the body, or when the time is over. */
    ByteBuffer next(long nanos) throws IOException, InterruptedException {
      long deadline = System.nanoTime() + nanos;
      while (!buffers.hasNext()) {
        if (ended) {
          return null;
        }
        Object piece = received.poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
        if (piece == null) {
          return null;
        }
        if (piece == END) {
          ended = true;
          return null;
        }
        if (piece instanceof Throwable) {
          Throwable cause = (Throwable) piece;
          throw new IOException(describe(cause), cause);
        }
        @SuppressWarnings("unchecked")
        List<ByteBuffer> list = (List<ByteBuffer>) piece;
        buffers = list.iterator();
        subscription.request(1);
      }
      return buffers.next();
    }

    /**
     * Cancels only a body not read to its end: over HTTP/2, cancelling resets
     * the stream, and a server that sees many resets closes the connection
     * the other calls share.
     */
    synchronized void close() {
      closed = true;
      if (!ended && subscription != null) {
        subscription.cancel();
      }
    }

    @Override
    public synchronized void onSubscribe(Flow.Subscription subscription) {
      this.subscription = subscription;
      if (closed) {
        subscription.cancel();
      } else {
        subscription.request(1);
      }
    }

    @Override
    public void onNext(List<ByteBuffer> item) {
      received.add(item);
    }

    @Override
    public void onError(Throwable throwable) {
      received.add(throwable);
    }

    @Override
    public void onComplete() {
      received.add(END);
    }

    @Override
    public CompletionStage<Body> getBody() {
      // Right away: the answer comes back with the headers, and the body is read after.
      return CompletableFuture.completedFuture(this);
    }
  }
}
