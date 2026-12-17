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

package io.ubik.extension;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The phones that ring first, to set with {@link IncomingCallsUpdate.Builder#setPhoneListConfig}.
 * Create one with {@link #of}.
 *
 * <p>The API checks the rest and answers 400: a ring time from 5 to 120
 * seconds, at most 48 phones, each a phone of your organization assigned to a
 * user.
 */
public final class ExtensionPhoneListConfig {

  private final long ringTimeSeconds;
  private final List<String> phoneIds;

  private ExtensionPhoneListConfig(long ringTimeSeconds, List<String> phoneIds) {
    this.ringTimeSeconds = ringTimeSeconds;
    this.phoneIds = phoneIds;
  }

  /**
   * The phones that ring together, and for how long.
   *
   * @param ringTimeSeconds how long they ring, in seconds, from 5 to 120
   * @param phoneIds the phones' ids; none: no phone rings
   */
  public static ExtensionPhoneListConfig of(long ringTimeSeconds, String... phoneIds) {
    Objects.requireNonNull(phoneIds, "phoneIds");
    List<String> ids = new ArrayList<>();
    for (String id : phoneIds) {
      ids.add(Objects.requireNonNull(id, "phoneIds"));
    }
    return new ExtensionPhoneListConfig(ringTimeSeconds, Collections.unmodifiableList(ids));
  }

  /** How long the phones ring, in seconds. */
  public long getRingTimeSeconds() {
    return ringTimeSeconds;
  }

  /** The phones' ids. */
  public List<String> getPhoneIds() {
    return phoneIds;
  }

  JsonObject toJson() {
    JsonObject json = new JsonObject();
    json.add("phone_list", phones(phoneIds));
    json.addProperty("ring_time_seconds", ringTimeSeconds);
    return json;
  }

  static JsonArray phones(List<String> phoneIds) {
    JsonArray list = new JsonArray();
    for (String id : phoneIds) {
      JsonObject phone = new JsonObject();
      phone.addProperty("id", id);
      list.add(phone);
    }
    return list;
  }
}
