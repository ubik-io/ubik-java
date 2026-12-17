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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;

/** A device's keep-alive answer. */
public final class PingResult {

  @SerializedName("response_timestamp_milli")
  private long responseTimestampMilli;
  @SerializedName("latency_milli")
  private long latencyMilli;

  private PingResult() {}

  /**
   * When the device answered, in Unix milliseconds.
   */
  public long getResponseTimestampMilli() {
    return responseTimestampMilli;
  }

  /**
   * The answer's latency, in milliseconds.
   */
  public long getLatencyMilli() {
    return latencyMilli;
  }
}
