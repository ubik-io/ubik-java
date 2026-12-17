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
 * A subscribe route being followed ({@code client.storage().subscribe()},
 * {@code client.audio().subscribe()}). It reconnects on its own after a close,
 * an error or 60 seconds of silence, until {@link #close()}. It stays open
 * after a final status: close it, with try-with-resources for example.
 */
public interface Subscription extends AutoCloseable {

  /** Stops following: closes the websocket and any reconnection. Closing twice is safe. */
  @Override
  void close();
}
