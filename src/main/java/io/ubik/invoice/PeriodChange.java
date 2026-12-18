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

/** A user, phone number or add-on added or removed during the period. */
public final class PeriodChange {

  @SerializedName("timestamp_milli")
  private long timestampMilli;
  @SerializedName("subject_type")
  private String subjectType;
  @SerializedName("subject_label")
  private String subjectLabel;
  @SerializedName("change")
  private String change;
  @SerializedName("daily_cents")
  private long dailyCents;

  private PeriodChange() {}

  /**
   * When, in milliseconds since 1970-01-01 UTC.
   */
  public long getTimestampMilli() {
    return timestampMilli;
  }

  /**
   * What was added or removed:
   * <ul>
   *   <li>USER: a user.
   *   <li>PHONE_NUMBER: a phone number.
   *   <li>CALL_RECORDING: a user's call recording add-on.
   *   <li>FAX: your organization's fax add-on.
   * </ul>
   *
   * <p>SubjectType.UNRECOGNIZED for a value this library doesn't know; getSubjectTypeValue() gives it.
   */
  public SubjectType getSubjectType() {
    return SubjectType.fromValue(subjectType);
  }

  /** The subjectType as the API sent it. */
  public String getSubjectTypeValue() {
    return subjectType;
  }

  /**
   * The user's name (USER, CALL_RECORDING), the phone number (PHONE_NUMBER), or your organization's name (FAX).
   */
  public String getSubjectLabel() {
    return subjectLabel;
  }

  /**
   * ADDED or REMOVED.
   *
   * <p>Change.UNRECOGNIZED for a value this library doesn't know; getChangeValue() gives it.
   */
  public Change getChange() {
    return Change.fromValue(change);
  }

  /** The change as the API sent it. */
  public String getChangeValue() {
    return change;
  }

  /**
   * What it costs a whole day, in cents of the currency.
   */
  public long getDailyCents() {
    return dailyCents;
  }
}
