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

package io.ubik.contact;

import io.ubik.SubscriptionListener;
import java.util.List;

/**
 * What {@link Contacts#subscribe} calls: the notices, and the list's change
 * number, which lets an app that keeps a copy of the contacts read them only when they changed.
 */
public interface ContactListener extends SubscriptionListener<ChangeNotice> {

  /**
   * The change number of each list followed, once per websocket: after the opening, after a
   * reconnection, and when the websocket is renewed (every 10 minutes).
   *
   * <ul>
   *   <li>The number you hold: nothing changed, keep your copy.
   *   <li>Another number: read the list again, and keep the number only if every page gave the
   *       same {@link ContactPage#getSeq}.
   * </ul>
   *
   * <p>A notice's {@link ChangeNotice#getSeq} becomes your number only when it is yours plus one
   * and you have read the contact again; otherwise keep yours, and the next onSeq tells you to
   * read the list. Notices can come before onSeq, and out of order.
   *
   * <p>The listener is called one call at a time, so reads made in it are in order. If you hand
   * them to other threads, still do them one at a time, in the order the calls come: a late answer
   * must not replace a newer one.
   *
   * <p>When the number can't be read, onSeq isn't called: read the list if it hasn't come a few
   * seconds after subscribe() or {@link #onReconnect}, that read too one at a time with the others. (When a websocket is renewed, it can come
   * before onReconnect.) Does nothing by default.
   */
  default void onSeq(List<ListSeq> seqList) {}
}
