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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * When the connection is told to stop. Over HTTP/2, cancelling a complete
 * answer resets its stream; a server that sees many resets closes the
 * connection, and every other call on it fails. The test servers speak
 * HTTP/1.1, where this can't show, so the client is played here.
 */
@Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class HttpTest {

  private static final HttpRequest.Builder REQUEST =
      HttpRequest.newBuilder(URI.create("https://ubik.example/a"));

  @Test
  void aCompleteAnswerIsNeverCancelled() throws Exception {
    PlayedClient client = new PlayedClient(true, "{\"id\":", "1}");
    try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofSeconds(5))) {
      assertEquals("{\"id\":1}", answer.readText());
      assertNull(answer.read(), "still the end");
    }
    assertEquals(0, client.cancelled);
  }

  @Test
  void anAnswerWithoutABodyIsNeverCancelled() throws Exception {
    PlayedClient client = new PlayedClient(true);
    try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofSeconds(5))) {
      assertEquals("", answer.readText());
    }
    assertEquals(0, client.cancelled);
  }

  @Test
  void anAnswerLeftBeforeItsEndIsCancelled() throws Exception {
    PlayedClient client = new PlayedClient(true, "a", "b");
    try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofSeconds(5))) {
      assertEquals("a", new String(answer.read(), StandardCharsets.UTF_8));
    }
    assertEquals(1, client.cancelled);
  }

  @Test
  void anAnswerThatStallsIsCancelled() throws Exception {
    PlayedClient client = new PlayedClient(false, "a");
    try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofMillis(100))) {
      assertThrows(IOException.class, answer::readText);
    }
    assertEquals(1, client.cancelled);
  }

  @Test
  void aCompleteAnswerOfTheLengthAnnouncedIsRead() throws Exception {
    PlayedClient client = new PlayedClient(true, "abcd");
    client.contentLength = "4";
    try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofSeconds(5))) {
      assertEquals("abcd", answer.readText());
    }
  }

  /** Over HTTP/2, a server can end the stream early without an error. */
  @Test
  void anAnswerShorterThanAnnouncedIsCut() throws Exception {
    for (int status : new int[] {200, 201}) {
      PlayedClient client = new PlayedClient(true, "abcd");
      client.status = status;
      client.contentLength = "100";
      try (Http.Answer answer = Http.send(client, REQUEST, Duration.ofSeconds(5))) {
        IOException e = assertThrows(IOException.class, answer::readText);
        assertEquals("the answer was cut: 4 bytes of 100", e.getMessage());
      }
    }
  }

  /** On Java 11, the answer still comes after an interrupt, and must free its connection. */
  @Test
  void anAnswerThatComesAfterAnInterruptIsCancelled() {
    PlayedClient client = new PlayedClient(true, "a", "b");
    client.interrupted = true;
    assertThrows(
        InterruptedException.class, () -> Http.send(client, REQUEST, Duration.ofSeconds(5)));
    assertEquals(0, client.cancelled);
    client.lateAnswer.run();
    assertEquals(1, client.cancelled);
  }

  /** The interrupt can also come once the headers are in, before send returns. */
  @Test
  void anInterruptAfterTheHeadersCancelsTheAnswer() {
    PlayedClient client = new PlayedClient(true, "a", "b");
    client.interruptedAfterHeaders = true;
    assertThrows(
        InterruptedException.class, () -> Http.send(client, REQUEST, Duration.ofSeconds(5)));
    assertEquals(1, client.cancelled);
  }

  /** Gives these pieces as they are asked for, then the end, or nothing more. */
  private static final class PlayedClient extends HttpClient {
    private final boolean ends;
    private final String[] pieces;
    private int cancelled;
    private String contentLength;
    private int status = 200;
    private boolean interrupted;
    private boolean interruptedAfterHeaders;
    private Runnable lateAnswer;

    PlayedClient(boolean ends, String... pieces) {
      this.ends = ends;
      this.pieces = pieces;
    }

    @Override
    public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler)
        throws InterruptedException {
      if (interrupted) {
        lateAnswer = () -> play(request, handler);
        throw new InterruptedException();
      }
      HttpResponse<T> response = play(request, handler);
      if (interruptedAfterHeaders) {
        throw new InterruptedException();
      }
      return response;
    }

    private <T> HttpResponse<T> play(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
      HttpResponse.BodySubscriber<T> body = handler.apply(null);
      body.onSubscribe(
          new Flow.Subscription() {
            private int next;

            @Override
            public void request(long n) {
              if (next < pieces.length) {
                String piece = pieces[next++];
                body.onNext(List.of(ByteBuffer.wrap(piece.getBytes(StandardCharsets.UTF_8))));
              } else if (ends && next++ == pieces.length) {
                body.onComplete();
              }
            }

            @Override
            public void cancel() {
              cancelled++;
            }
          });
      T value = body.getBody().toCompletableFuture().join();
      return new HttpResponse<T>() {
        @Override
        public int statusCode() {
          return status;
        }

        @Override
        public T body() {
          return value;
        }

        @Override
        public HttpRequest request() {
          return request;
        }

        @Override
        public Optional<HttpResponse<T>> previousResponse() {
          return Optional.empty();
        }

        @Override
        public HttpHeaders headers() {
          return HttpHeaders.of(
              contentLength == null ? Map.of() : Map.of("Content-Length", List.of(contentLength)),
              (a, b) -> true);
        }

        @Override
        public Optional<javax.net.ssl.SSLSession> sslSession() {
          return Optional.empty();
        }

        @Override
        public URI uri() {
          return request.uri();
        }

        @Override
        public Version version() {
          return Version.HTTP_2;
        }
      };
    }

    @Override
    public <T> CompletableFuture<HttpResponse<T>> sendAsync(
        HttpRequest request, HttpResponse.BodyHandler<T> handler) {
      throw new UnsupportedOperationException();
    }

    @Override
    public <T> CompletableFuture<HttpResponse<T>> sendAsync(
        HttpRequest request,
        HttpResponse.BodyHandler<T> handler,
        HttpResponse.PushPromiseHandler<T> push) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<CookieHandler> cookieHandler() {
      return Optional.empty();
    }

    @Override
    public Optional<Duration> connectTimeout() {
      return Optional.empty();
    }

    @Override
    public Redirect followRedirects() {
      return Redirect.NEVER;
    }

    @Override
    public Optional<ProxySelector> proxy() {
      return Optional.empty();
    }

    @Override
    public SSLContext sslContext() {
      throw new UnsupportedOperationException();
    }

    @Override
    public SSLParameters sslParameters() {
      throw new UnsupportedOperationException();
    }

    @Override
    public Optional<Authenticator> authenticator() {
      return Optional.empty();
    }

    @Override
    public Version version() {
      return Version.HTTP_2;
    }

    @Override
    public Optional<Executor> executor() {
      return Optional.empty();
    }
  }
}
