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
 * One leg of one of your organization's phones, summarized.
 */
public final class QualityLeg {

  @SerializedName("leg_id")
  private String legId;
  @SerializedName("side")
  private String side;
  @SerializedName("resource")
  private LegTarget resource;
  @SerializedName("codec_name")
  private String codecName;
  @SerializedName("ptime_milli")
  private int ptimeMilli;
  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("end_timestamp_milli")
  private long endTimestampMilli;
  @SerializedName("page_count")
  private int pageCount;
  @SerializedName("page_duration_sec")
  private int pageDurationSec;
  @SerializedName("complete")
  private boolean complete;
  @SerializedName("loss_percent")
  private Double lossPercent;
  @SerializedName("lost_packets")
  private Long lostPackets;
  @SerializedName("jitter_milli")
  private Double jitterMilli;

  private QualityLeg() {}

  /**
   * The leg's id, for {@link Cdrs#getQualityPage}.
   */
  public String getLegId() {
    return legId;
  }

  /**
   * Which side of the call the phone was on.
   * <ul>
   *   <li>CALLER: the phone placed the call.
   *   <li>CALLEE: the phone was called.
   * </ul>
   * <p>QualityLegSide.UNRECOGNIZED for a value this library doesn't know; getSideValue() gives it.
   */
  public QualityLegSide getSide() {
    return QualityLegSide.fromValue(side);
  }

  /** The side as the API sent it. */
  public String getSideValue() {
    return side;
  }

  /**
   * The phone on the leg, as in the CDR's resources; null when unknown.
   */
  public LegTarget getResource() {
    return resource;
  }

  /**
   * The audio codec's name.
   */
  public String getCodecName() {
    return codecName;
  }

  /**
   * The audio in one packet, in milliseconds.
   */
  public int getPtimeMilli() {
    return ptimeMilli;
  }

  /**
   * When the leg's audio started, in Unix milliseconds.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * When the leg's audio ended, in Unix milliseconds.
   */
  public long getEndTimestampMilli() {
    return endTimestampMilli;
  }

  /**
   * How many pages {@link Cdrs#getQualityPage} has for this leg, from 0.
   */
  public int getPageCount() {
    return pageCount;
  }

  /**
   * How long one page covers, in seconds.
   */
  public int getPageDurationSec() {
    return pageDurationSec;
  }

  /**
   * False when the leg's final report never arrived.
   */
  public boolean getComplete() {
    return complete;
  }

  /**
   * The share of packets that didn't play, lost on the network or discarded before playing, in
   * percent. null when the leg has no summary (see complete): nothing was measured. 0 is a
   * measurement.
   */
  public Double getLossPercent() {
    return lossPercent;
  }

  /**
   * How many packets didn't play: the count behind loss_percent. A few packets lost in a long call
   * round loss_percent to 0; this count still shows them. null when the leg has no summary.
   */
  public Long getLostPackets() {
    return lostPackets;
  }

  /**
   * The interarrival jitter (RFC 3550), in milliseconds. null when the leg has no summary.
   */
  public Double getJitterMilli() {
    return jitterMilli;
  }
}
