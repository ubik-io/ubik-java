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

import com.google.gson.annotations.SerializedName;

/** An open interval of a day, from start to end. Create one with {@link #of(int, int, int, int)}. */
public final class TimeInterval {

  @SerializedName("start_hours")
  private int startHours;
  @SerializedName("start_minutes")
  private int startMinutes;
  @SerializedName("end_hours")
  private int endHours;
  @SerializedName("end_minutes")
  private int endMinutes;

  private TimeInterval() {}

  /**
   * An interval, from start to end.
   *
   * @throws IllegalArgumentException when an hour isn't 0 to 23, a minute isn't 0 to 59, or the end
   *     isn't after the start
   */
  public static TimeInterval of(int startHours, int startMinutes, int endHours, int endMinutes) {
    check(startHours, 23, "startHours");
    check(startMinutes, 59, "startMinutes");
    check(endHours, 23, "endHours");
    check(endMinutes, 59, "endMinutes");
    if (endHours * 60 + endMinutes <= startHours * 60 + startMinutes) {
      throw new IllegalArgumentException("the end must be after the start");
    }
    TimeInterval interval = new TimeInterval();
    interval.startHours = startHours;
    interval.startMinutes = startMinutes;
    interval.endHours = endHours;
    interval.endMinutes = endMinutes;
    return interval;
  }

  private static void check(int value, int max, String name) {
    if (value < 0 || value > max) {
      throw new IllegalArgumentException(name + " must be between 0 and " + max);
    }
  }

  /**
   * The start's hour, 0 to 23.
   */
  public int getStartHours() {
    return startHours;
  }

  /**
   * The start's minutes, 0 to 59.
   */
  public int getStartMinutes() {
    return startMinutes;
  }

  /**
   * The end's hour, 0 to 23.
   */
  public int getEndHours() {
    return endHours;
  }

  /**
   * The end's minutes, 0 to 59.
   */
  public int getEndMinutes() {
    return endMinutes;
  }
}
