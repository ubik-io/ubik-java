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

import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpResponse.BodySubscriber;
import java.net.http.HttpResponse.BodySubscribers;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Sends requests with a timeout that covers the whole answer: the JDK's own
 * stops once the headers are in, so a body that stalls would block forever.
 * Internal: not part of this library's API.
 */
public final class Http {

  private Http() {}

  /**
   * Sends a request and reads the answer whole, as UTF-8 text.
   *
   * @throws IOException when no whole answer came within the timeout
   */
  public static HttpResponse<String> sendForText(
      HttpClient client, HttpRequest.Builder request, Duration timeout)
      throws IOException, InterruptedException {
    Cancellable body = new Cancellable(BodySubscribers.ofString(StandardCharsets.UTF_8));
    CompletableFuture<HttpResponse<String>> future =
        client.sendAsync(request.timeout(timeout).build(), info -> body);
    try {
      return future.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
    } catch (TimeoutException e) {
      throw timedOut(timeout);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof IOException) {
        throw (IOException) e.getCause();
      }
      throw new IOException(e.getCause());
    } finally {
      // Does nothing once the answer is in. On Java 11, cancelling the future doesn't free the connection.
      body.cancel();
      future.cancel(true);
    }
  }

  /**
   * Sends a request and returns once the headers are in. The rest of the
   * timeout is for the body.
   *
   * @throws IOException when no answer came within the timeout
   */
  public static Streamed sendForStream(
      HttpClient client, HttpRequest.Builder request, Duration timeout)
      throws IOException, InterruptedException {
    long start = System.nanoTime();
    HttpResponse<InputStream> response =
        client.send(request.timeout(timeout).build(), BodyHandlers.ofInputStream());
    return new Streamed(response, timeout, timeout.toNanos() - (System.nanoTime() - start));
  }

  private static HttpTimeoutException timedOut(Duration timeout) {
    return new HttpTimeoutException("no complete answer within " + timeout.toMillis() + " ms");
  }

  /** An answer whose body is read as it comes. Close it. */
  public static final class Streamed implements AutoCloseable {
    private final HttpResponse<InputStream> response;
    private final Duration timeout;
    /** Completed with true by the timer, or with false once the body is read. */
    private final CompletableFuture<Boolean> deadline = new CompletableFuture<>();

    private Streamed(HttpResponse<InputStream> response, Duration timeout, long nanosLeft) {
      this.response = response;
      this.timeout = timeout;
      // Closing the stream wakes a read that waits for more.
      deadline.thenAccept(
          late -> {
            if (late) {
              closeQuietly(response.body());
            }
          });
      deadline.completeOnTimeout(true, Math.max(0, nanosLeft), TimeUnit.NANOSECONDS);
    }

    public int statusCode() {
      return response.statusCode();
    }

    /** Reads up to the buffer's size; -1 at the end of the body. */
    public int read(byte[] buffer) throws IOException {
      int count;
      try {
        count = response.body().read(buffer);
      } catch (IOException e) {
        throw isLate() ? timedOut(timeout) : e;
      }
      // A stream closed by the timer must never look like a complete file.
      if (count < 0 && !deadline.complete(false) && isLate()) {
        throw timedOut(timeout);
      }
      return count;
    }

    /** The whole body, as UTF-8 text. */
    public String readText() throws IOException {
      java.io.ByteArrayOutputStream text = new java.io.ByteArrayOutputStream();
      byte[] buffer = new byte[8192];
      for (int count = read(buffer); count >= 0; count = read(buffer)) {
        text.write(buffer, 0, count);
      }
      return text.toString(StandardCharsets.UTF_8);
    }

    private boolean isLate() {
      return deadline.getNow(false);
    }

    @Override
    public void close() {
      deadline.complete(false);
      closeQuietly(response.body());
    }

    private static void closeQuietly(InputStream in) {
      try {
        in.close();
      } catch (IOException e) {
        // Nothing left to free.
      }
    }
  }

  /** A body subscriber that can be told to stop. */
  private static final class Cancellable implements BodySubscriber<String> {
    private final BodySubscriber<String> body;
    private Flow.Subscription subscription;
    private boolean cancelled;

    Cancellable(BodySubscriber<String> body) {
      this.body = body;
    }

    synchronized void cancel() {
      cancelled = true;
      if (subscription != null) {
        subscription.cancel();
      }
    }

    @Override
    public void onSubscribe(Flow.Subscription subscription) {
      synchronized (this) {
        this.subscription = subscription;
        if (cancelled) {
          subscription.cancel();
          return;
        }
      }
      body.onSubscribe(subscription);
    }

    @Override
    public void onNext(List<ByteBuffer> item) {
      body.onNext(item);
    }

    @Override
    public void onError(Throwable throwable) {
      body.onError(throwable);
    }

    @Override
    public void onComplete() {
      body.onComplete();
    }

    @Override
    public CompletionStage<String> getBody() {
      return body.getBody();
    }
  }
}
