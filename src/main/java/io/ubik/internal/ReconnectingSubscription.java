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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import io.ubik.ConnectionException;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIKException;
import java.net.http.HttpTimeoutException;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

/**
 * Follows a subscribe route, as the TypeScript SDK does: opens its websocket
 * (the token in the Authorization header only), gives each DATA message to
 * the listener and answers PING. Then reconnects on its own, on the backoff
 * curve, until close() or a refusal that trying again can't fix.
 *
 * <p>A RECONNECT_SOON (the server closes the socket in close_in_ms) opens the
 * next socket at once. Once open it takes over, and the previous one keeps
 * delivering until the server closes it: both deliver meanwhile, so an update
 * can come twice. onReconnect is called only when the previous one closed
 * early or never showed it still worked.
 *
 * <p>Everything runs on the subscription's own daemon thread, which also
 * runs its timers, so the listener is called one at a time and in order.
 * Internal: not part of this library's API.
 */
public final class ReconnectingSubscription<T> implements Subscription {

  /** The body of the routes' 400 to a plain GET: the request isn't a websocket opening. */
  static final String NOT_A_WEBSOCKET_OPENING = "Bad Request";

  /** The token endpoint's refusals seen by subscriptions, by identity, kept while in use. */
  private static final Set<UBIKException> TOKEN_ERRORS =
      Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

  private final Transport transport;
  private final ApiRequest route;
  private final String path;
  private final Class<T> type;
  private final SubscriptionListener<T> listener;
  /** The route's own message types besides DATA: each one's data, decoded, goes to its consumer. */
  private final Map<String, Consumer<String>> onMessage;
  private final SubscriptionSettings settings;
  private final Backoff backoff;
  private final ScheduledThreadPoolExecutor executor;
  private final Object lock = new Object();
  private final CompletableFuture<Void> started = new CompletableFuture<>();

  private volatile boolean closed;
  private volatile Socket socket;
  /** The previous socket, after a RECONNECT_SOON, until it closes; null otherwise. */
  private volatile Retiring retiring;
  /** An update may have been missed: onReconnect at the next message. */
  private boolean missed;
  /** The thread blocked in an opening, which close() interrupts; null otherwise. */
  private Thread opening;
  private boolean isStarted;
  private boolean newTokenTried;
  private int timeouts;
  private ScheduledFuture<?> healthy;

  private ReconnectingSubscription(
      Transport transport,
      ApiRequest route,
      String path,
      Class<T> type,
      SubscriptionListener<T> listener,
      Map<String, Consumer<String>> onMessage) {
    this.transport = transport;
    this.route = route;
    this.path = path;
    this.type = type;
    this.listener = listener;
    this.onMessage = onMessage;
    this.settings = SubscriptionSettings.current();
    this.backoff = new Backoff(settings);
    this.executor =
        new ScheduledThreadPoolExecutor(
            1,
            runnable -> {
              Thread thread = new Thread(runnable, "ubik-subscription");
              thread.setDaemon(true);
              return thread;
            });
    executor.setRemoveOnCancelPolicy(true);
    executor.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
  }

  /**
   * Opens the route's websocket and returns once it is open.
   *
   * @param route a GET of the route, with its query and the scope it needs
   * @param path the route's path, for messages
   * @throws UBIKException the route's refusal ({@link io.ubik.NotFoundException}, 410, 500...),
   *     or {@link ConnectionException} when no opening got an answer
   */
  public static <T> Subscription subscribe(
      Transport transport,
      ApiRequest route,
      String path,
      Class<T> type,
      SubscriptionListener<T> listener) {
    return subscribe(transport, route, path, type, listener, Collections.emptyMap());
  }

  /**
   * As above, for a route that also sends messages of its own.
   *
   * @param onMessage by message type, what gets each message's decoded data (JSON)
   */
  public static <T> Subscription subscribe(
      Transport transport,
      ApiRequest route,
      String path,
      Class<T> type,
      SubscriptionListener<T> listener,
      Map<String, Consumer<String>> onMessage) {
    if (listener == null) {
      throw new NullPointerException("listener");
    }
    ReconnectingSubscription<T> subscription =
        new ReconnectingSubscription<>(transport, route, path, type, listener, onMessage);
    subscription.start();
    return subscription;
  }

  private void start() {
    run(() -> firstOpening(1, null));
    try {
      started.get();
    } catch (InterruptedException e) {
      close();
      Thread.currentThread().interrupt();
      throw new UBIKException("Subscribing to " + path + " was interrupted", 0, "", e);
    } catch (ExecutionException e) {
      close();
      Throwable cause = e.getCause();
      if (cause instanceof UBIKException) {
        throw (UBIKException) cause;
      }
      throw new UBIKException("Opening the websocket " + path + " failed", 0, "", cause);
    }
  }

  /** Stops following: closes the socket, a pending reconnection and every timer. */
  @Override
  public void close() {
    synchronized (lock) {
      if (closed) {
        return;
      }
      closed = true;
      if (opening != null) {
        opening.interrupt();
      }
    }
    executor.shutdown();
    started.completeExceptionally(new ConnectionException("The subscription was closed", "", null));
    Socket current = socket;
    socket = null;
    if (current != null) {
      current.close();
    }
    Retiring old = retiring;
    retiring = null;
    if (old != null) {
      old.socket.close();
    }
  }

  private void firstOpening(int attempt, UBIKException last) {
    schedule(
        () -> {
          if (closed) {
            return;
          }
          backoff.attempted();
          Outcome outcome = openOnce();
          switch (outcome.kind) {
            case OPEN:
              isStarted = true;
              started.complete(null);
              return;
            case CLOSED:
              return;
            case STOP:
              started.completeExceptionally(outcome.error);
              return;
            default:
              UBIKException newLast = outcome.error != null ? outcome.error : last;
              if (attempt < settings.firstOpeningAttempts) {
                firstOpening(attempt + 1, newLast);
              } else {
                started.completeExceptionally(newLast != null ? newLast : neverAccepted());
              }
          }
        },
        backoff.nextDelayMs());
  }

  private ConnectionException neverAccepted() {
    String timedOut =
        timeouts > 0
            ? ", " + timeouts + " of them timed out after " + settings.openingTimeout.toMillis() + " ms,"
            : "";
    return new ConnectionException(
        "The websocket "
            + path
            + " was never accepted: "
            + settings.firstOpeningAttempts
            + " openings failed"
            + timedOut
            + " while the route answered a plain GET as one it would open (400 Bad Request)",
        "",
        null);
  }

  /** Reopens on the backoff curve, until open, closed or refused for good. */
  private void reconnect() {
    schedule(
        () -> {
          if (closed) {
            return;
          }
          backoff.attempted();
          Outcome outcome = openOnce();
          switch (outcome.kind) {
            case OPEN:
              callOnReconnect();
              return;
            case STOP:
              close();
              callSafely(() -> listener.onError(outcome.error));
              return;
            case RETRY:
              if (!closed) {
                reconnect();
              }
              return;
            default:
              return;
          }
        },
        backoff.nextDelayMs());
  }

  /**
   * One opening. A failed one is asked why with a plain GET: the route checks
   * the token, the organization, the id and the status before it looks for a
   * websocket opening, and Java 11 gives no body with a refused opening.
   */
  private Outcome openOnce() {
    return openOnce(false);
  }

  /**
   * forRenewal: the next socket after a RECONNECT_SOON. Its failure is not asked why (the current
   * socket stays), and an open one is returned without taking over.
   */
  private Outcome openOnce(boolean forRenewal) {
    synchronized (lock) {
      if (closed) {
        return Outcome.CLOSED_OUTCOME;
      }
      opening = Thread.currentThread();
    }
    try {
      return openOnceInterruptibly(forRenewal);
    } catch (RuntimeException e) {
      // A failure that isn't the API's (in the token's signing, for example) stops: never a hang.
      return closed
          ? Outcome.CLOSED_OUTCOME
          : Outcome.stop(new UBIKException("Opening the websocket " + path + " failed", 0, "", e));
    } finally {
      synchronized (lock) {
        opening = null;
        // An interrupt from close() never reaches the listener.
        Thread.interrupted();
      }
    }
  }

  private Outcome openOnceInterruptibly(boolean forRenewal) {
    String token;
    try {
      token = transport.getAccessToken(route.scope());
    } catch (UBIKException e) {
      if (closed) {
        return Outcome.CLOSED_OUTCOME;
      }
      return forRenewal ? Outcome.retry(e) : failed(e, true);
    }
    Socket next = new Socket();
    CompletableFuture<WebSocket> future;
    try {
      future = transport.openWebSocket(route, token, settings.openingTimeout, next);
    } catch (IllegalArgumentException e) {
      return Outcome.stop(new UBIKException("Opening the websocket " + path + " failed", 0, "", e));
    }
    WebSocket webSocket = null;
    try {
      webSocket =
          future.get(settings.openingTimeout.toMillis() + 1000, TimeUnit.MILLISECONDS);
    } catch (TimeoutException e) {
      timeouts++;
      abortWhenOpen(future);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof HttpTimeoutException) {
        timeouts++;
      }
    } catch (InterruptedException e) {
      abortWhenOpen(future);
      return Outcome.CLOSED_OUTCOME;
    }
    if (closed) {
      if (webSocket != null) {
        webSocket.abort();
      }
      return Outcome.CLOSED_OUTCOME;
    }
    if (webSocket != null) {
      next.webSocket = webSocket;
      if (forRenewal) {
        return Outcome.open(next);
      }
      socket = next;
      if (closed) {
        // close() ran meanwhile, before it could see this socket.
        next.close();
        return Outcome.CLOSED_OUTCOME;
      }
      isOpen();
      next.armSilence();
      return Outcome.OPEN_OUTCOME;
    }
    return forRenewal ? Outcome.retry(null) : askWhy();
  }

  private static void abortWhenOpen(CompletableFuture<WebSocket> future) {
    future.whenComplete(
        (webSocket, error) -> {
          if (webSocket != null) {
            webSocket.abort();
          }
        });
  }

  private Outcome askWhy() {
    UBIKException refusal = refusalOf(transport, route);
    if (closed) {
      return Outcome.CLOSED_OUTCOME;
    }
    return refusal == null ? Outcome.retry(null) : failed(refusal, isTokenError(refusal));
  }

  /**
   * The route's refusal of a plain GET, or null when it would open the
   * websocket: a 400 "Bad Request" (the answer to a request that isn't a
   * websocket opening; the routes' own 400, "Missing org_id", is a refusal)
   * or a 503 (the service is stopping). No answer gives the
   * ConnectionException; a token the token endpoint refused gives its
   * refusal, which {@link #isTokenError} recognizes.
   */
  public static UBIKException refusalOf(Transport transport, ApiRequest route) {
    ApiResponse response;
    try {
      response = transport.send(route);
    } catch (ConnectionException e) {
      return e;
    } catch (UBIKException e) {
      // The token endpoint refused (or the thread was interrupted).
      TOKEN_ERRORS.add(e);
      return e;
    }
    int status = response.getStatusCode();
    boolean wouldOpen =
        response.isSuccess()
            || status == 503
            || (status == 400 && NOT_A_WEBSOCKET_OPENING.equals(response.getText()));
    if (wouldOpen) {
      return null;
    }
    try {
      response.check();
    } catch (UBIKException refusal) {
      return refusal;
    }
    return null;
  }

  /** True when the error is the token endpoint's, not the route's. */
  public static boolean isTokenError(UBIKException error) {
    return TOKEN_ERRORS.contains(error);
  }

  /** True when trying again can't fix the refusal. */
  public static boolean isFinal(UBIKException refusal) {
    return classify(refusal, isTokenError(refusal)) == Classification.STOP;
  }

  /** How a failed opening is handled, as the TypeScript SDK's classify. */
  private Outcome failed(UBIKException error, boolean isTokenError) {
    if (isTokenError) {
      TOKEN_ERRORS.add(error);
    }
    switch (classify(error, isTokenError)) {
      case RETRY:
        return Outcome.retry(error);
      case RETRY_MAX:
        // Reconnections only: subscribe() keeps the normal curve for its first openings.
        if (isStarted) {
          backoff.resetToMax();
        }
        return Outcome.retry(error);
      case NEW_TOKEN:
        if (newTokenTried) {
          return Outcome.stop(error);
        }
        newTokenTried = true;
        transport.invalidateToken(route.scope());
        return Outcome.retry(error);
      default:
        return Outcome.stop(error);
    }
  }

  /**
   * retry: no answer, the token endpoint failing (5xx), or the route busy or
   * stopping (502, 503, 504); retry-max: 429; new-token: the route refused the
   * token (401); stop: anything trying again can't fix (the route's own 500,
   * 404, 403, 410, a token the token endpoint refused).
   */
  static Classification classify(UBIKException error, boolean isTokenError) {
    if (error instanceof ConnectionException) {
      return Classification.RETRY;
    }
    int status = error.getStatusCode();
    if (status == 429) {
      return Classification.RETRY_MAX;
    }
    if (isTokenError) {
      return status >= 500 ? Classification.RETRY : Classification.STOP;
    }
    if (status == 502 || status == 503 || status == 504) {
      return Classification.RETRY;
    }
    if (status == 401) {
      return Classification.NEW_TOKEN;
    }
    return Classification.STOP;
  }

  /** A socket opened: the curve resets once it stays up. */
  private void isOpen() {
    newTokenTried = false;
    if (healthy != null) {
      healthy.cancel(false);
    }
    healthy = schedule(backoff::reset, settings.healthyAfter.toMillis());
  }

  private void receive(Socket from, String text) {
    if (closed) {
      return;
    }
    // The current socket, and after a RECONNECT_SOON the previous one: both deliver.
    Retiring old = retiring != null && retiring.socket == from ? retiring : null;
    if (from != socket && old == null) {
      return;
    }
    from.armSilence();
    if (old != null && System.nanoTime() - old.openedAtNanos >= settings.renewalProofAfter.toNanos()) {
      old.proven = true;
    }
    JsonObject message;
    try {
      message = Json.GSON.fromJson(text, JsonObject.class);
    } catch (JsonParseException e) {
      return;
    }
    if (message == null) {
      return;
    }
    String messageType = stringOf(message.get("type"));
    String data = stringOf(message.get("data_base64"));
    if (messageType == null || data == null) {
      return;
    }
    if (missed) {
      callOnReconnect();
      if (closed) {
        // onReconnect called close().
        return;
      }
    }
    if ("PING".equals(messageType)) {
      JsonObject pong = new JsonObject();
      pong.addProperty("type", "PONG");
      pong.addProperty("data_base64", data);
      from.send(pong.toString());
      return;
    }
    if ("RECONNECT_SOON".equals(messageType)) {
      if (from == socket) {
        renew(closesAt(data));
      }
      return;
    }
    Consumer<String> own = onMessage.get(messageType);
    if (own == null && !"DATA".equals(messageType)) {
      // A message type this library doesn't know yet: skipped.
      return;
    }
    T update;
    try {
      String json = new String(Base64.getDecoder().decode(data), StandardCharsets.UTF_8);
      if (own != null) {
        callSafely(() -> own.accept(json));
        return;
      }
      update = Json.GSON.fromJson(json, type);
    } catch (IllegalArgumentException | JsonParseException e) {
      return;
    }
    if (update != null) {
      callSafely(() -> listener.onUpdate(update));
    }
  }

  /**
   * Opens the next socket while the current one still works. Once open, it takes over, and the
   * previous one keeps delivering until the server closes it: closed here at once, it could lose
   * an update the next one doesn't get either. If the opening fails, the current one stays; when
   * it closes, the normal reconnection runs. The opening blocks this thread: messages that come
   * meanwhile, on either socket, wait their turn.
   *
   * @param closesAt when the server closes the current socket (System.nanoTime()), or null when
   *     it doesn't say
   */
  private void renew(Long closesAt) {
    Outcome outcome = openOnce(true);
    if (closed) {
      if (outcome.socket != null) {
        ((Socket) outcome.socket).close();
      }
      return;
    }
    if (outcome.kind != Kind.OPEN) {
      return;
    }
    Socket old = socket;
    // Still retiring the one before: no time left to see whether it missed an update.
    boolean unfinished = takeRetiring() != null;
    Socket next = (Socket) outcome.socket;
    socket = next;
    if (closed) {
      // close() ran meanwhile and may have missed both sockets.
      next.close();
      if (old != null) {
        old.close();
      }
      return;
    }
    isOpen();
    next.armSilence();
    // The old one closed while the next one was opening: its close is still queued.
    boolean oldDropped = old == null || old.peerClosed;
    if (old != null && closesAt != null && !unfinished && !oldDropped) {
      retire(old, next, closesAt);
      if (closed) {
        // close() ran before the old socket was kept: it didn't see it.
        takeRetiring();
      }
      return;
    }
    if (old != null) {
      old.close();
    }
    callOnReconnect();
  }

  /** Keeps the previous socket until the server closes it, as announced. */
  private void retire(Socket old, Socket successor, long closesAt) {
    Retiring next = new Retiring(old, successor, System.nanoTime(), closesAt);
    retiring = next;
    long waitMs =
        // Rounded up: never before the margin has passed.
        TimeUnit.NANOSECONDS.toMillis(Math.max(0, closesAt - System.nanoTime()) + 999_999)
            + settings.renewalCloseMargin.toMillis();
    next.timer = schedule(this::retired, waitMs);
  }

  /** Closes the previous socket and forgets it. */
  private Retiring takeRetiring() {
    Retiring old = retiring;
    retiring = null;
    if (old != null) {
      if (old.timer != null) {
        old.timer.cancel(false);
      }
      old.socket.close();
    }
    return old;
  }

  /**
   * The previous socket is done. An update may have been missed when it closed early, or never
   * showed it still worked once its successor was open. What ended it may have ended the
   * successor too, so onReconnect waits for the successor's next message (a PING at most 20 s
   * later), or for the reconnection that replaces it.
   */
  private void retired() {
    Retiring old = takeRetiring();
    // The successor closed too: its reconnection calls onReconnect.
    if (old == null || old.successor != socket) {
      return;
    }
    boolean early = System.nanoTime() < old.closesAtNanos - settings.renewalCloseMargin.toNanos();
    if (early || !old.proven) {
      missed = true;
    }
  }

  private void callOnReconnect() {
    missed = false;
    if (closed) {
      return;
    }
    callSafely(listener::onReconnect);
  }

  /** When the server closes the socket (System.nanoTime()), from close_in_ms; null when it doesn't say. */
  private static Long closesAt(String dataBase64) {
    try {
      JsonObject data =
          Json.GSON.fromJson(
              new String(Base64.getDecoder().decode(dataBase64), StandardCharsets.UTF_8), JsonObject.class);
      JsonElement closeInMs = data == null ? null : data.get("close_in_ms");
      if (closeInMs != null
          && closeInMs.isJsonPrimitive()
          && closeInMs.getAsJsonPrimitive().isNumber()
          && closeInMs.getAsDouble() > 0) {
        return System.nanoTime() + (long) (closeInMs.getAsDouble() * 1_000_000);
      }
    } catch (IllegalArgumentException | JsonParseException e) {
      // No usable close_in_ms.
    }
    return null;
  }

  private static String stringOf(JsonElement element) {
    return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
  }

  /** The open socket closed, failed or went silent: reconnect. */
  private void dropped(Socket from) {
    if (from.ended) {
      return;
    }
    from.ended = true;
    from.disarmSilence();
    Retiring old = retiring;
    if (old != null && old.socket == from) {
      retired();
      return;
    }
    if (from != socket || closed) {
      return;
    }
    socket = null;
    if (healthy != null) {
      healthy.cancel(false);
    }
    reconnect();
  }

  /**
   * Calls one of the listener's methods. A RuntimeException it throws is
   * dropped: a caller's bug never ends the subscription.
   */
  private static void callSafely(Runnable call) {
    try {
      call.run();
    } catch (RuntimeException ignored) {
      // Ignored, as in the TypeScript SDK: catch your own exceptions.
    }
  }

  private void run(Runnable task) {
    try {
      executor.execute(task);
    } catch (RejectedExecutionException closedAlready) {
      // Closed: nothing more runs.
    }
  }

  private ScheduledFuture<?> schedule(Runnable task, long delayMs) {
    try {
      return executor.schedule(task, delayMs, TimeUnit.MILLISECONDS);
    } catch (RejectedExecutionException closedAlready) {
      return null;
    }
  }

  enum Classification {
    RETRY,
    RETRY_MAX,
    NEW_TOKEN,
    STOP
  }

  private enum Kind {
    OPEN,
    CLOSED,
    RETRY,
    STOP
  }

  /** What one opening gave. */
  private static final class Outcome {
    static final Outcome OPEN_OUTCOME = new Outcome(Kind.OPEN, null);
    static final Outcome CLOSED_OUTCOME = new Outcome(Kind.CLOSED, null);

    final Kind kind;
    final UBIKException error;
    /**
     * The socket opened for a renewal, not yet taking over; null otherwise. An Object: this
     * class is static (it holds constants, which Java 11 refuses in an inner class) and Socket
     * isn't.
     */
    final Object socket;

    private Outcome(Kind kind, UBIKException error) {
      this(kind, error, null);
    }

    private Outcome(Kind kind, UBIKException error, Object socket) {
      this.kind = kind;
      this.error = error;
      this.socket = socket;
    }

    static Outcome open(Object socket) {
      return new Outcome(Kind.OPEN, null, socket);
    }

    static Outcome retry(UBIKException refusal) {
      return new Outcome(Kind.RETRY, refusal);
    }

    static Outcome stop(UBIKException error) {
      return new Outcome(Kind.STOP, error);
    }
  }

  /** The previous socket after a RECONNECT_SOON, until it closes. */
  private final class Retiring {
    final Socket socket;
    final Socket successor;
    final long openedAtNanos;
    final long closesAtNanos;
    boolean proven;
    ScheduledFuture<?> timer;

    Retiring(Socket socket, Socket successor, long openedAtNanos, long closesAtNanos) {
      this.socket = socket;
      this.successor = successor;
      this.openedAtNanos = openedAtNanos;
      this.closesAtNanos = closesAtNanos;
    }
  }

  /** One websocket: joins the parts of a message and hands each to the subscription's thread. */
  private final class Socket implements WebSocket.Listener {
    private final StringBuilder parts = new StringBuilder();
    private volatile WebSocket webSocket;
    private CompletableFuture<?> sending = CompletableFuture.completedFuture(null);
    private ScheduledFuture<?> silence;
    private volatile boolean ended;
    /** The server closed it or the connection failed (set on the JDK's thread). */
    private volatile boolean peerClosed;

    @Override
    public void onOpen(WebSocket webSocket) {
      this.webSocket = webSocket;
      webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
      parts.append(data);
      if (last) {
        String text = parts.toString();
        parts.setLength(0);
        run(() -> receive(this, text));
      }
      webSocket.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
      webSocket.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onPing(WebSocket webSocket, ByteBuffer message) {
      webSocket.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer message) {
      webSocket.request(1);
      return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
      peerClosed = true;
      run(() -> dropped(this));
      return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
      peerClosed = true;
      run(() -> dropped(this));
    }

    /** No message for the silence limit: drop it. */
    void armSilence() {
      disarmSilence();
      silence =
          schedule(
              () -> {
                Retiring old = retiring;
                if (this == socket || (old != null && old.socket == this)) {
                  webSocket.abort();
                  dropped(this);
                }
              },
              settings.silenceLimit.toMillis());
    }

    void disarmSilence() {
      if (silence != null) {
        silence.cancel(false);
        silence = null;
      }
    }

    /** One message at a time: the JDK refuses a send while another is pending. */
    void send(String text) {
      WebSocket open = webSocket;
      sending = sending.handle((result, error) -> null).thenCompose(ignored -> open.sendText(text, true));
    }

    /** Closes it here, normally, then drops the connection. */
    void close() {
      ended = true;
      WebSocket open = webSocket;
      if (open == null) {
        return;
      }
      try {
        open.sendClose(WebSocket.NORMAL_CLOSURE, "").whenComplete((result, error) -> open.abort());
      } catch (RuntimeException e) {
        open.abort();
      }
    }
  }
}
