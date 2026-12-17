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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

/** The backoff curve, as the TypeScript SDK's: no wait first, then ×1.5 up to the cap, ±50% jitter. */
class BackoffTest {

  private static SubscriptionSettings settings(double random) {
    return new SubscriptionSettings(
        Duration.ofSeconds(1), 1.5, Duration.ofSeconds(60), () -> random,
        Duration.ofSeconds(10), Duration.ofSeconds(60), Duration.ofSeconds(30), 3);
  }

  @Test
  void theCurveStartsAtNothingAndGrowsToItsCap() {
    Backoff backoff = new Backoff(settings(0.5));
    long[] expected = {0, 1000, 1500, 2250, 3375};
    for (long delay : expected) {
      assertEquals(delay, backoff.nextDelayMs(), 1);
    }
    for (int i = 0; i < 20; i++) {
      backoff.nextDelayMs();
    }
    assertEquals(60_000, backoff.nextDelayMs(), 1);
  }

  @Test
  void resetStartsOverAndResetToMaxJumpsToTheCap() {
    Backoff backoff = new Backoff(settings(0.5));
    backoff.nextDelayMs();
    backoff.nextDelayMs();
    backoff.reset();
    assertEquals(0, backoff.nextDelayMs());
    backoff.resetToMax();
    assertEquals(60_000, backoff.nextDelayMs(), 1);
  }

  @Test
  void theJitterIsHalfTheBaseEachWay() {
    Backoff low = new Backoff(settings(0));
    low.nextDelayMs();
    assertEquals(500, low.nextDelayMs(), 1);
    Backoff high = new Backoff(settings(0.999));
    high.nextDelayMs();
    long delay = high.nextDelayMs();
    assertTrue(delay >= 1490 && delay <= 1500, "about 1.5 times the base: " + delay);
  }

  @Test
  void theTimeSinceTheLastAttemptCounts() throws InterruptedException {
    Backoff backoff = new Backoff(settings(0.5));
    backoff.nextDelayMs();
    backoff.attempted();
    Thread.sleep(300);
    long delay = backoff.nextDelayMs();
    assertTrue(delay <= 720 && delay >= 600, "1000 ms less the 300 already waited: " + delay);
  }

  @Test
  void classifyFollowsTheTypeScriptRules() {
    assertEquals(ReconnectingSubscription.Classification.RETRY,
        ReconnectingSubscription.classify(new io.ubik.ConnectionException("x", "", null), false));
    assertEquals(ReconnectingSubscription.Classification.RETRY_MAX, classify(429, false));
    assertEquals(ReconnectingSubscription.Classification.RETRY_MAX, classify(429, true));
    assertEquals(ReconnectingSubscription.Classification.RETRY, classify(500, true));
    assertEquals(ReconnectingSubscription.Classification.RETRY, classify(503, true));
    assertEquals(ReconnectingSubscription.Classification.STOP, classify(401, true));
    assertEquals(ReconnectingSubscription.Classification.STOP, classify(400, true));
    for (int status : new int[] {502, 503, 504}) {
      assertEquals(ReconnectingSubscription.Classification.RETRY, classify(status, false));
    }
    assertEquals(ReconnectingSubscription.Classification.NEW_TOKEN, classify(401, false));
    for (int status : new int[] {400, 403, 404, 410, 500}) {
      assertEquals(ReconnectingSubscription.Classification.STOP, classify(status, false));
    }
  }

  private static ReconnectingSubscription.Classification classify(int status, boolean isTokenError) {
    return ReconnectingSubscription.classify(new io.ubik.UBIKException("x", status, "", null), isTokenError);
  }
}
