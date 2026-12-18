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

/** Your organization's billing schedule. */
public final class BillingSchedule {

  @SerializedName("org_id")
  private String orgId;
  @SerializedName("activation_timestamp_milli")
  private long activationTimestampMilli;
  @SerializedName("billing_period_days")
  private int billingPeriodDays;
  @SerializedName("current_period_start_timestamp_milli")
  private long currentPeriodStartTimestampMilli;
  @SerializedName("current_period_end_timestamp_milli")
  private long currentPeriodEndTimestampMilli;
  @SerializedName("next_invoice_timestamp_milli")
  private long nextInvoiceTimestampMilli;

  private BillingSchedule() {}

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * When billing started, the first period's start, in milliseconds since 1970-01-01 UTC.
   */
  public long getActivationTimestampMilli() {
    return activationTimestampMilli;
  }

  /**
   * How many days a billing period lasts.
   */
  public int getBillingPeriodDays() {
    return billingPeriodDays;
  }

  /**
   * The current period's start, in milliseconds since 1970-01-01 UTC.
   */
  public long getCurrentPeriodStartTimestampMilli() {
    return currentPeriodStartTimestampMilli;
  }

  /**
   * The current period's end, excluded, in milliseconds since 1970-01-01 UTC.
   */
  public long getCurrentPeriodEndTimestampMilli() {
    return currentPeriodEndTimestampMilli;
  }

  /**
   * When the next invoice is made, the current period's end, in milliseconds since 1970-01-01 UTC.
   */
  public long getNextInvoiceTimestampMilli() {
    return nextInvoiceTimestampMilli;
  }
}
