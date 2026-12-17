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
package io.ubik.audio;

import io.ubik.ConnectionException;
import io.ubik.Subscription;
import io.ubik.SubscriptionListener;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.ReconnectingSubscription;
import io.ubik.internal.Transport;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;

/**
 * Follows a subscribe route until a final status, as the TypeScript SDK's
 * waitForStatus. Each time the websocket opens (the first time, and after
 * each reconnection), the route is asked again with a plain GET: a status
 * reached between the route's check and the socket's start, or while the
 * socket was down, would otherwise never come.
 */
final class StatusWait<T> implements AutoCloseable {

  /** A final status, and the HTTP status that gave it. */
  static final class FinalStatus {
    final String status;
    final int statusCode;
    final String requestId;

    FinalStatus(String status, int statusCode, String requestId) {
      this.status = status;
      this.statusCode = statusCode;
      this.requestId = requestId;
    }
  }

  /** The status a refused follow (410, 500) stands for; throws for any other refusal. */
  interface OnRefused {
    FinalStatus apply(UBIKException refusal);
  }

  private final Transport transport;
  private final ApiRequest route;
  private final OnRefused onRefused;
  private final CompletableFuture<FinalStatus> result = new CompletableFuture<>();
  private final Object lock = new Object();
  private Subscription subscription;
  private boolean done;

  private StatusWait(Transport transport, ApiRequest route, OnRefused onRefused) {
    this.transport = transport;
    this.route = route;
    this.onRefused = onRefused;
  }

  /**
   * Follows the route; returns once its websocket is open, or refused with a
   * status (410, 500).
   *
   * @throws UBIKException any other refusal
   */
  static <T> StatusWait<T> start(
      Transport transport,
      ApiRequest route,
      String path,
      Class<T> type,
      Function<T, String> statusOf,
      Set<String> inProgress,
      OnRefused onRefused) {
    StatusWait<T> wait = new StatusWait<>(transport, route, onRefused);
    Subscription subscription;
    try {
      subscription =
          ReconnectingSubscription.subscribe(
              transport,
              route,
              path,
              type,
              new SubscriptionListener<T>() {
                @Override
                public void onUpdate(T update) {
                  String status = statusOf.apply(update);
                  if (status != null && !inProgress.contains(status)) {
                    wait.finish(() -> new FinalStatus(status, 101, ""));
                  }
                }

                @Override
                public void onReconnect() {
                  wait.askAgain();
                }

                @Override
                public void onError(UBIKException error) {
                  wait.finish(() -> wait.refused(error));
                }
              });
    } catch (UBIKException error) {
      if (!Thread.currentThread().isInterrupted() && saysStatus(error)) {
        wait.finish(() -> wait.refused(error));
        return wait;
      }
      throw error;
    }
    boolean isDone;
    synchronized (wait.lock) {
      wait.subscription = subscription;
      isDone = wait.done;
    }
    if (isDone) {
      // An update ended it before subscribe() returned.
      subscription.close();
    } else {
      wait.askAgain();
      if (Thread.currentThread().isInterrupted()) {
        // Interrupted during the check: stop here, before anything is uploaded.
        wait.close();
        throw new UBIKException("Following " + path + " was interrupted", 0, "", null);
      }
    }
    return wait;
  }

  /** The route's own 410 or 500 say the status; any other refusal, or a token's, is the error. */
  private static boolean saysStatus(UBIKException refusal) {
    int status = refusal.getStatusCode();
    return (status == 410 || status == 500)
        && !(refusal instanceof ConnectionException)
        && !ReconnectingSubscription.isTokenError(refusal);
  }

  private FinalStatus refused(UBIKException refusal) {
    if (!saysStatus(refusal)) {
      throw refusal;
    }
    return onRefused.apply(refusal);
  }

  /** Only a refusal for good ends the wait; one worth trying again is left to the subscription. */
  private void askAgain() {
    UBIKException refusal = ReconnectingSubscription.refusalOf(transport, route);
    if (refusal != null && ReconnectingSubscription.isFinal(refusal)) {
      finish(() -> refused(refusal));
    }
  }

  /** The first end wins; its outcome runs only then. */
  private void finish(java.util.function.Supplier<FinalStatus> outcome) {
    Subscription toClose;
    synchronized (lock) {
      if (done) {
        return;
      }
      done = true;
      toClose = subscription;
    }
    if (toClose != null) {
      toClose.close();
    }
    try {
      result.complete(outcome.get());
    } catch (UBIKException e) {
      result.completeExceptionally(e);
    } catch (RuntimeException e) {
      result.completeExceptionally(new UBIKException("Reading the status failed", 0, "", e));
    }
  }

  /**
   * Waits for the final status.
   *
   * @throws UBIKException the error that ended the wait; an interrupt keeps the flag
   */
  FinalStatus await() {
    try {
      return result.get();
    } catch (InterruptedException e) {
      close();
      Thread.currentThread().interrupt();
      throw new UBIKException("Waiting for the status was interrupted", 0, "", e);
    } catch (ExecutionException e) {
      throw (UBIKException) e.getCause();
    }
  }

  /** Stops waiting: closes the subscription. */
  @Override
  public void close() {
    finish(
        () -> {
          throw new ConnectionException("The wait was closed", "", null);
        });
  }
}
