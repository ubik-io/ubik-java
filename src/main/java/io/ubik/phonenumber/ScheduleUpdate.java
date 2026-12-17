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
package io.ubik.phonenumber;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.ubik.internal.Json;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The business hours to change, day by day, for {@link
 * UpdatePhoneNumberRequest.Builder#setBusinessHours} or {@link
 * io.ubik.extension.UpdateExtensionRequest.Builder#setBusinessHours}. A day
 * not set stays as it is; a day set with no interval is closed all day. The
 * hours are in the phone number's or the extension's time zone.
 *
 * <pre>{@code
 * ScheduleUpdate.newBuilder()
 *     .setMonday(TimeInterval.of(9, 0, 12, 0), TimeInterval.of(13, 0, 17, 0))
 *     .setSunday()
 *     .build();
 * }</pre>
 *
 * <p>A day's intervals go in order, without overlap: the API refuses others
 * with a 400.
 */
public final class ScheduleUpdate {

  private final Map<String, List<TimeInterval>> days;

  private ScheduleUpdate(Builder builder) {
    this.days = new LinkedHashMap<>(builder.days);
  }

  /** Starts a new change: no day set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The JSON sent. Internal: not part of this library's API. */
  public JsonObject toJson() {
    JsonObject json = new JsonObject();
    for (Map.Entry<String, List<TimeInterval>> day : days.entrySet()) {
      JsonArray intervals = new JsonArray();
      for (TimeInterval interval : day.getValue()) {
        intervals.add(Json.GSON.toJsonTree(interval));
      }
      JsonObject value = new JsonObject();
      value.add("value", intervals);
      json.add(day.getKey(), value);
    }
    return json;
  }

  /** Builds a {@link ScheduleUpdate}. */
  public static final class Builder {
    private final Map<String, List<TimeInterval>> days = new LinkedHashMap<>();

    private Builder() {}

    /** Monday's open intervals; none: closed all day. */
    public Builder setMonday(TimeInterval... intervals) {
      return set("monday", intervals);
    }

    /** Tuesday's open intervals; none: closed all day. */
    public Builder setTuesday(TimeInterval... intervals) {
      return set("tuesday", intervals);
    }

    /** Wednesday's open intervals; none: closed all day. */
    public Builder setWednesday(TimeInterval... intervals) {
      return set("wednesday", intervals);
    }

    /** Thursday's open intervals; none: closed all day. */
    public Builder setThursday(TimeInterval... intervals) {
      return set("thursday", intervals);
    }

    /** Friday's open intervals; none: closed all day. */
    public Builder setFriday(TimeInterval... intervals) {
      return set("friday", intervals);
    }

    /** Saturday's open intervals; none: closed all day. */
    public Builder setSaturday(TimeInterval... intervals) {
      return set("saturday", intervals);
    }

    /** Sunday's open intervals; none: closed all day. */
    public Builder setSunday(TimeInterval... intervals) {
      return set("sunday", intervals);
    }

    /** Builds the change. */
    public ScheduleUpdate build() {
      return new ScheduleUpdate(this);
    }

    private Builder set(String day, TimeInterval[] intervals) {
      Objects.requireNonNull(intervals, day);
      List<TimeInterval> list = new ArrayList<>();
      for (TimeInterval interval : intervals) {
        list.add(Objects.requireNonNull(interval, day));
      }
      days.put(day, Collections.unmodifiableList(list));
      return this;
    }
  }
}
