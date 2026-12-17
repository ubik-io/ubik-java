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

/**
 * What a subscription calls. The calls come one at a time and in order, on the
 * subscription's own daemon thread, never on the thread that subscribed. A
 * method may block: the next update waits its turn. A method that throws is
 * ignored: the subscription goes on, and nothing is logged. Catch your own
 * exceptions.
 *
 * @param <T> the update the route sends
 */
public interface SubscriptionListener<T> {

  /**
   * Each update the route sends, as it comes. Around a reconnection the same
   * update can come twice: handle it so that twice does no harm.
   */
  void onUpdate(T update);

  /**
   * After a reconnection. The route keeps no cursor: updates sent while the
   * websocket was down are lost, so read the current state again ({@code
   * get()}). Does nothing by default.
   */
  default void onReconnect() {}

  /**
   * When a reconnection is refused for good: a refusal that trying again can't fix, such as a
   * token no longer a member of the organization (403), a token refused twice (401), or, for a
   * file, a file gone ({@link NotFoundException}), already DONE (410) or failed (500). The
   * subscription is closed by then. Does nothing by default.
   */
  default void onError(UBIKException error) {}
}
