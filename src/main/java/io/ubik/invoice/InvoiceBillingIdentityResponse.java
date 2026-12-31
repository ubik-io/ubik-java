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

/** One billing identity's part of an invoice. As on the invoice, subtotal_cents minus discount_total_cents plus every tax's amount_cents is total_cents. */
public final class InvoiceBillingIdentityResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("name")
  private String name;
  @SerializedName("subtotal_cents")
  private long subtotalCents;
  @SerializedName("discount_total_cents")
  private long discountTotalCents;
  @SerializedName("taxes")
  private List<CustomerTaxResponse> taxes;
  @SerializedName("total_cents")
  private long totalCents;
  @SerializedName("line_items")
  private List<CustomerLineItemResponse> lineItems;

  private InvoiceBillingIdentityResponse() {}

  /**
   * The billing identity's id; empty for the costs under none.
   */
  public String getId() {
    return id;
  }

  /**
   * The billing identity's name when the invoice was made, even if it was renamed or removed since; empty for the costs under none.
   */
  public String getName() {
    return name;
  }

  /**
   * Its charges before promotions and taxes, in cents of the currency.
   */
  public long getSubtotalCents() {
    return subtotalCents;
  }

  /**
   * What the promotions take off its charges, as a positive amount, in cents of the currency.
   */
  public long getDiscountTotalCents() {
    return discountTotalCents;
  }

  /**
   * Its share of each of the invoice's taxes, 9-1-1 fees included. A share is rounded so that the shares add up to the tax, and can be a cent away from the rate times base_cents. For a 9-1-1 fee, quantity counts the phone numbers it had during the period.
   */
  public List<CustomerTaxResponse> getTaxes() {
    return taxes == null ? Collections.emptyList() : Collections.unmodifiableList(taxes);
  }

  /**
   * Its total, taxes included, in cents of the currency.
   */
  public long getTotalCents() {
    return totalCents;
  }

  /**
   * Its share of the invoice's lines, each with the id of the invoice's line. quantity is its own time, minutes or pages; for what every billing identity shares (BASE_FEE, the fax add-on, a promotion), it is the invoice line's.
   */
  public List<CustomerLineItemResponse> getLineItems() {
    return lineItems == null ? Collections.emptyList() : Collections.unmodifiableList(lineItems);
  }
}
