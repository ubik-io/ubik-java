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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * The calls to outside numbers that started in one half-hour.
 */
public final class OutboundTotalRow {

  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("call_count")
  private int callCount;
  @SerializedName("answered_count")
  private int answeredCount;
  @SerializedName("billable_duration_milli")
  private long billableDurationMilli;
  @SerializedName("billable_count_list")
  private List<Integer> billableCountList;

  private OutboundTotalRow() {}

  /**
   * The half-hour's start, in Unix milliseconds: on the hour or the half-hour, in UTC.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * The calls.
   */
  public int getCallCount() {
    return callCount;
  }

  /**
   * The calls the called number answered: a person, a voicemail or a virtual receptionist (they
   * can't be told apart).
   */
  public int getAnsweredCount() {
    return answeredCount;
  }

  /**
   * The answered calls' total length, from the answer to the end, in milliseconds. 0 when no call
   * was answered.
   */
  public long getBillableDurationMilli() {
    return billableDurationMilli;
  }

  /**
   * The answered calls by length, one count per band of billable_band_list_milli. All 0 when no
   * call was answered.
   * <p>Empty when absent.
   */
  public List<Integer> getBillableCountList() {
    return billableCountList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(billableCountList);
  }
}
