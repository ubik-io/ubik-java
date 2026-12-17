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

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

/**
 * The timings of every subscription, as the TypeScript SDK's. Internal: not
 * part of this library's API; the tests shorten them.
 */
public final class SubscriptionSettings {

  /** The first non-zero base delay between openings. */
  public final Duration initialDelay;
  /** Each base delay is the previous one times this. */
  public final double backoffFactor;
  /** The base delay's cap. With jitter a delay can be up to 1.5 times it. */
  public final Duration maxDelay;
  /** A number in [0, 1), for the jitter. */
  public final DoubleSupplier random;
  /** A socket open this long resets the curve. */
  public final Duration healthyAfter;
  /** No message for this long: the socket is dropped (the routes send PING every 20 s). */
  public final Duration silenceLimit;
  /** How long an opening may take. */
  public final Duration openingTimeout;
  /** The openings subscribe() tries before it gives up. */
  public final int firstOpeningAttempts;
  /**
   * After a RECONNECT_SOON, the old socket shows it missed nothing by a message this long after
   * the next one opened (a PING comes every 20 s).
   */
  public final Duration renewalProofAfter;
  /**
   * How far from the announced time the old socket may close. Earlier, an update may have been
   * missed; later, it is closed here.
   */
  public final Duration renewalCloseMargin;

  /** The settings every subscription uses. */
  public static final SubscriptionSettings DEFAULT =
      new SubscriptionSettings(
          Duration.ofSeconds(1),
          1.5,
          Duration.ofSeconds(60),
          () -> ThreadLocalRandom.current().nextDouble(),
          Duration.ofSeconds(10),
          Duration.ofSeconds(60),
          Duration.ofSeconds(30),
          3,
          Duration.ofSeconds(2),
          Duration.ofSeconds(2));

  private static volatile SubscriptionSettings current = DEFAULT;

  public SubscriptionSettings(
      Duration initialDelay,
      double backoffFactor,
      Duration maxDelay,
      DoubleSupplier random,
      Duration healthyAfter,
      Duration silenceLimit,
      Duration openingTimeout,
      int firstOpeningAttempts) {
    this(
        initialDelay,
        backoffFactor,
        maxDelay,
        random,
        healthyAfter,
        silenceLimit,
        openingTimeout,
        firstOpeningAttempts,
        Duration.ofSeconds(2),
        Duration.ofSeconds(2));
  }

  /** The settings, with the RECONNECT_SOON proof delay and close margin. */
  public SubscriptionSettings(
      Duration initialDelay,
      double backoffFactor,
      Duration maxDelay,
      DoubleSupplier random,
      Duration healthyAfter,
      Duration silenceLimit,
      Duration openingTimeout,
      int firstOpeningAttempts,
      Duration renewalProofAfter,
      Duration renewalCloseMargin) {
    this.initialDelay = initialDelay;
    this.backoffFactor = backoffFactor;
    this.maxDelay = maxDelay;
    this.random = random;
    this.healthyAfter = healthyAfter;
    this.silenceLimit = silenceLimit;
    this.openingTimeout = openingTimeout;
    this.firstOpeningAttempts = firstOpeningAttempts;
    this.renewalProofAfter = renewalProofAfter;
    this.renewalCloseMargin = renewalCloseMargin;
  }

  /** The settings a new subscription takes. */
  public static SubscriptionSettings current() {
    return current;
  }

  /** Sets the settings new subscriptions take. For tests. */
  public static void set(SubscriptionSettings settings) {
    current = settings;
  }
}
