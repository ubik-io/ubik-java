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
import java.util.Collections;
import java.util.List;

/** An invoice in full. subtotal_cents minus discount_total_cents plus every tax's amount_cents is total_cents. */
public final class InvoiceResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("invoice_number")
  private String invoiceNumber;
  @SerializedName("status")
  private String status;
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
  @SerializedName("subtotal_cents")
  private long subtotalCents;
  @SerializedName("discount_total_cents")
  private long discountTotalCents;
  @SerializedName("total_cents")
  private long totalCents;
  @SerializedName("amount_paid_cents")
  private long amountPaidCents;
  @SerializedName("taxes")
  private List<CustomerTaxResponse> taxes;
  @SerializedName("line_items")
  private List<CustomerLineItemResponse> lineItems;
  @SerializedName("billing_identities")
  private List<InvoiceBillingIdentityResponse> billingIdentities;

  private InvoiceResponse() {}

  /**
   * The invoice's id.
   */
  public String getId() {
    return id;
  }

  /**
   * Your organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * The invoice's number, as printed on it.
   */
  public String getInvoiceNumber() {
    return invoiceNumber;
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
   * When payment is due, in milliseconds since 1970-01-01 UTC. An equipment order's invoice, paid when ordered, is due when issued.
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
   * The charges before promotions and taxes, in cents of the currency.
   */
  public long getSubtotalCents() {
    return subtotalCents;
  }

  /**
   * What the promotions take off, as a positive amount, in cents of the currency.
   */
  public long getDiscountTotalCents() {
    return discountTotalCents;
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
   * The taxes, 9-1-1 fees included, as printed on the invoice; empty when none.
   */
  public List<CustomerTaxResponse> getTaxes() {
    return taxes == null ? Collections.emptyList() : Collections.unmodifiableList(taxes);
  }

  /**
   * The invoice's lines. Empty on an equipment order's invoice, whose items are on its PDF.
   */
  public List<CustomerLineItemResponse> getLineItems() {
    return lineItems == null ? Collections.emptyList() : Collections.unmodifiableList(lineItems);
  }

  /**
   * The invoice split by billing identity, by name, the costs under none last. Their amounts add up to the invoice's, line by line and tax by tax. Empty when the invoice isn't split. That is the case when, as it was made, your organization had no billing identity and the invoice had no cost of a removed one. An equipment order's invoice and an invoice from UBIK's previous platform are never split.
   */
  public List<InvoiceBillingIdentityResponse> getBillingIdentities() {
    return billingIdentities == null ? Collections.emptyList() : Collections.unmodifiableList(billingIdentities);
  }
}
