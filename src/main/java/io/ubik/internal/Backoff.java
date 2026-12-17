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

/**
 * The delays between openings: each is a base delay on an exponential curve
 * plus or minus 50% jitter, so clients don't retry in step. After reset() the
 * next attempt waits nothing; then the initial delay, times the factor each
 * time, up to the cap. The time since the last attempt counts toward the
 * delay. Adapted, like the TypeScript SDK's, from Firestore's
 * ExponentialBackoff. Internal: not part of this library's API.
 */
public final class Backoff {

  private final SubscriptionSettings settings;
  private double currentBaseMs;
  private long lastAttemptNanos;

  public Backoff(SubscriptionSettings settings) {
    this.settings = settings;
    this.lastAttemptNanos = System.nanoTime();
  }

  /** The next attempt waits nothing; the curve starts over. */
  public void reset() {
    currentBaseMs = 0;
  }

  /** The next attempt waits the most (a 429: the server asks for less load). */
  public void resetToMax() {
    currentBaseMs = settings.maxDelay.toMillis();
  }

  /** How long to wait before the next attempt, in milliseconds, and moves the curve on. */
  public long nextDelayMs() {
    long desired =
        (long) Math.floor(currentBaseMs + (settings.random.getAsDouble() - 0.5) * currentBaseMs);
    long soFar = Math.max(0, (System.nanoTime() - lastAttemptNanos) / 1_000_000);
    long remaining = Math.max(0, desired - soFar);
    currentBaseMs *= settings.backoffFactor;
    currentBaseMs = Math.max(currentBaseMs, settings.initialDelay.toMillis());
    currentBaseMs = Math.min(currentBaseMs, settings.maxDelay.toMillis());
    return remaining;
  }

  /** Marks the start of an attempt, once its delay has passed. */
  public void attempted() {
    lastAttemptNanos = System.nanoTime();
  }
}
