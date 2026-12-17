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
import java.util.Collections;
import java.util.List;

/** The business hours, per weekday. An empty day is closed all day. */
public final class Schedule {

  @SerializedName("monday")
  private List<TimeInterval> monday;
  @SerializedName("tuesday")
  private List<TimeInterval> tuesday;
  @SerializedName("wednesday")
  private List<TimeInterval> wednesday;
  @SerializedName("thursday")
  private List<TimeInterval> thursday;
  @SerializedName("friday")
  private List<TimeInterval> friday;
  @SerializedName("saturday")
  private List<TimeInterval> saturday;
  @SerializedName("sunday")
  private List<TimeInterval> sunday;

  private Schedule() {}

  /**
   * Monday's open intervals, in order.
   */
  public List<TimeInterval> getMonday() {
    return monday == null ? Collections.emptyList() : Collections.unmodifiableList(monday);
  }

  /**
   * Tuesday's open intervals, in order.
   */
  public List<TimeInterval> getTuesday() {
    return tuesday == null ? Collections.emptyList() : Collections.unmodifiableList(tuesday);
  }

  /**
   * Wednesday's open intervals, in order.
   */
  public List<TimeInterval> getWednesday() {
    return wednesday == null ? Collections.emptyList() : Collections.unmodifiableList(wednesday);
  }

  /**
   * Thursday's open intervals, in order.
   */
  public List<TimeInterval> getThursday() {
    return thursday == null ? Collections.emptyList() : Collections.unmodifiableList(thursday);
  }

  /**
   * Friday's open intervals, in order.
   */
  public List<TimeInterval> getFriday() {
    return friday == null ? Collections.emptyList() : Collections.unmodifiableList(friday);
  }

  /**
   * Saturday's open intervals, in order.
   */
  public List<TimeInterval> getSaturday() {
    return saturday == null ? Collections.emptyList() : Collections.unmodifiableList(saturday);
  }

  /**
   * Sunday's open intervals, in order.
   */
  public List<TimeInterval> getSunday() {
    return sunday == null ? Collections.emptyList() : Collections.unmodifiableList(sunday);
  }
}
