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

/**
 * The calls one user or one phone placed in the period.
 */
public final class OutboundResourceRow {

  @SerializedName("resource")
  private OutboundResourceRef resource;
  @SerializedName("call_count")
  private int callCount;
  @SerializedName("answered_count")
  private int answeredCount;
  @SerializedName("billable_duration_milli")
  private long billableDurationMilli;

  private OutboundResourceRow() {}

  /**
   * The user or the phone that placed the calls, looked up as it is now.
   */
  public OutboundResourceRef getResource() {
    return resource;
  }

  /**
   * The calls it placed.
   */
  public int getCallCount() {
    return callCount;
  }

  /**
   * Those the called number answered: a person, a voicemail or a virtual receptionist.
   */
  public int getAnsweredCount() {
    return answeredCount;
  }

  /**
   * Their total length, from the answer to the end, in milliseconds. 0 when none was answered.
   */
  public long getBillableDurationMilli() {
    return billableDurationMilli;
  }
}
