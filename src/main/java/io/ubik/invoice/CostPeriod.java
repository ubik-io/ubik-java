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

/** One billing period's cost, in cents of the currency. For an invoiced period, base_fee + users + call_recording + fax + phone_numbers + calls - promotions + taxes is its total. */
public final class CostPeriod {

  @SerializedName("period_start_timestamp_milli")
  private long periodStartTimestampMilli;
  @SerializedName("period_end_timestamp_milli")
  private long periodEndTimestampMilli;
  @SerializedName("kind")
  private String kind;
  @SerializedName("invoice_id")
  private String invoiceId;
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
  @SerializedName("taxes_cents")
  private long taxesCents;
  @SerializedName("promotions_cents")
  private long promotionsCents;
  @SerializedName("total_cents")
  private long totalCents;

  private CostPeriod() {}

  /**
   * The period's start, in milliseconds since 1970-01-01 UTC.
   */
  public long getPeriodStartTimestampMilli() {
    return periodStartTimestampMilli;
  }

  /**
   * The period's end, excluded, in milliseconds since 1970-01-01 UTC.
   */
  public long getPeriodEndTimestampMilli() {
    return periodEndTimestampMilli;
  }

  /**
   * The period's kind:
   * <ul>
   *   <li>INVOICED: a period a monthly invoice billed.
   *   <li>FORECAST: a period not invoiced yet; only total_cents is set (the latest invoice's total), every other amount is 0 and invoice_id is empty.
   * </ul>
   *
   * <p>CostPeriodKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public CostPeriodKind getKind() {
    return CostPeriodKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * The invoice's id; empty for a FORECAST period, which has no invoice.
   */
  public String getInvoiceId() {
    return invoiceId;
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
   * The fax add-on and its extra pages. In cents of the currency.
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

  /**
   * The taxes, 9-1-1 fees included. In cents of the currency.
   */
  public long getTaxesCents() {
    return taxesCents;
  }

  /**
   * What the promotions took off, as a positive amount. In cents of the currency.
   */
  public long getPromotionsCents() {
    return promotionsCents;
  }

  /**
   * The invoice's total, taxes included; for a FORECAST period, the latest invoice's total.
   */
  public long getTotalCents() {
    return totalCents;
  }
}
