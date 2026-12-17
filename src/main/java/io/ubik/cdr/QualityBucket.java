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
 * One slice of a page.
 */
public final class QualityBucket {

  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("jitter_buffer_milli")
  private Double jitterBufferMilli;
  @SerializedName("network_milli")
  private Double networkMilli;
  @SerializedName("lost")
  private int lost;

  private QualityBucket() {}

  /**
   * When the slice starts, in Unix milliseconds.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * How long UBIK held the audio in this slice, in milliseconds: the average time from a received
   * packet's arrival to its decoding, plus the average time to send a mixed frame out. null when
   * the slice had neither a played received packet nor a sent frame.
   */
  public Double getJitterBufferMilli() {
    return jitterBufferMilli;
  }

  /**
   * How far a received packet's arrival strayed from its timing, compared with the packet received
   * before it, in milliseconds (0 when on time): the largest in the slice, not an average. null
   * when no received packet of the slice could be compared with the one before it (only sent audio,
   * a new stream, a timing jump over 1 second, or no earlier packet).
   */
  public Double getNetworkMilli() {
    return networkMilli;
  }

  /**
   * The packets lost in this slice.
   */
  public int getLost() {
    return lost;
  }
}
