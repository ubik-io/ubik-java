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

/** An invoice as the list shows it. total_cents minus amount_paid_cents is still owed. */
public final class InvoiceSummary {

  @SerializedName("id")
  private String id;
  @SerializedName("invoice_number")
  private String invoiceNumber;
  @SerializedName("period_start_timestamp_milli")
  private long periodStartTimestampMilli;
  @SerializedName("period_end_timestamp_milli")
  private long periodEndTimestampMilli;
  @SerializedName("issued_timestamp_milli")
  private long issuedTimestampMilli;
  @SerializedName("due_timestamp_milli")
  private long dueTimestampMilli;
  @SerializedName("currency")
  private String currency;
  @SerializedName("total_cents")
  private long totalCents;
  @SerializedName("amount_paid_cents")
  private long amountPaidCents;
  @SerializedName("status")
  private String status;

  private InvoiceSummary() {}

  /**
   * The invoice's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The invoice's number, as printed on it.
   */
  public String getInvoiceNumber() {
    return invoiceNumber;
  }

  /**
   * The start of the billing period the invoice bills, in milliseconds since 1970-01-01 UTC. On an equipment order's invoice, which bills no period, its issue time.
   */
  public long getPeriodStartTimestampMilli() {
    return periodStartTimestampMilli;
  }

  /**
   * The end of the billing period, excluded (the next period's start), in milliseconds since 1970-01-01 UTC. On an equipment order's invoice, its issue time.
   */
  public long getPeriodEndTimestampMilli() {
    return periodEndTimestampMilli;
  }

  /**
   * When the invoice was issued, in milliseconds since 1970-01-01 UTC.
   */
  public long getIssuedTimestampMilli() {
    return issuedTimestampMilli;
  }

  /**
   * When payment is due, in milliseconds since 1970-01-01 UTC; past it, an unpaid invoice is OVERDUE. An equipment order's invoice, paid when ordered, is due when issued.
   */
  public long getDueTimestampMilli() {
    return dueTimestampMilli;
  }

  /**
   * The currency's three-letter code (CAD).
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * The total, taxes included, in cents of the currency.
   */
  public long getTotalCents() {
    return totalCents;
  }

  /**
   * What has been settled on the invoice, by payments, credit notes or account credit, in cents of the currency.
   */
  public long getAmountPaidCents() {
    return amountPaidCents;
  }

  /**
   * The invoice's payment status.
   *
   * <p>InvoiceStatus.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public InvoiceStatus getStatus() {
    return InvoiceStatus.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }
}
