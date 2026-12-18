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

package io.ubik.invoice;

import com.google.gson.annotations.SerializedName;

/** One day of the period and what it costs, by kind of charge, in cents of the currency. Calls ahead are your organization's average for that weekday over the last four weeks. */
public final class PeriodDay {

  @SerializedName("start_timestamp_milli")
  private long startTimestampMilli;
  @SerializedName("end_timestamp_milli")
  private long endTimestampMilli;
  @SerializedName("kind")
  private String kind;
  @SerializedName("base_fee_cents")
  private long baseFeeCents;
  @SerializedName("users_cents")
  private long usersCents;
  @SerializedName("call_recording_cents")
  private long callRecordingCents;
  @SerializedName("fax_cents")
  private long faxCents;
  @SerializedName("phone_numbers_cents")
  private long phoneNumbersCents;
  @SerializedName("calls_cents")
  private long callsCents;

  private PeriodDay() {}

  /**
   * The day's start (midnight in the time zone given, or the period's start), in milliseconds since 1970-01-01 UTC.
   */
  public long getStartTimestampMilli() {
    return startTimestampMilli;
  }

  /**
   * The day's end, excluded, in milliseconds since 1970-01-01 UTC.
   */
  public long getEndTimestampMilli() {
    return endTimestampMilli;
  }

  /**
   * Which day it is:
   * <ul>
   *   <li>ACTUAL: a day gone by.
   *   <li>TODAY: today; its calls are those so far.
   *   <li>FORECAST: a day ahead.
   * </ul>
   *
   * <p>PeriodDayKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public PeriodDayKind getKind() {
    return PeriodDayKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * The base fee. In cents of the currency.
   */
  public long getBaseFeeCents() {
    return baseFeeCents;
  }

  /**
   * The users. In cents of the currency.
   */
  public long getUsersCents() {
    return usersCents;
  }

  /**
   * The call recording add-on. In cents of the currency.
   */
  public long getCallRecordingCents() {
    return callRecordingCents;
  }

  /**
   * The fax add-on's fee; its extra pages are in fax. In cents of the currency.
   */
  public long getFaxCents() {
    return faxCents;
  }

  /**
   * The phone numbers. In cents of the currency.
   */
  public long getPhoneNumbersCents() {
    return phoneNumbersCents;
  }

  /**
   * The calls. In cents of the currency.
   */
  public long getCallsCents() {
    return callsCents;
  }
}
