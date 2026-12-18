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

/** A fee per billing period that includes a quantity, then a price per unit beyond it. */
public final class MeteredRate {

  @SerializedName("code")
  private String code;
  @SerializedName("recurring_amount_cents")
  private long recurringAmountCents;
  @SerializedName("included_quantity")
  private long includedQuantity;
  @SerializedName("overage_amount_cents")
  private long overageAmountCents;
  @SerializedName("unit")
  private String unit;
  @SerializedName("suspendable")
  private boolean suspendable;

  private MeteredRate() {}

  /**
   * The charge's code, as asked.
   */
  public String getCode() {
    return code;
  }

  /**
   * The fee for a whole billing period, in cents of the currency.
   */
  public long getRecurringAmountCents() {
    return recurringAmountCents;
  }

  /**
   * The units a whole billing period includes.
   */
  public long getIncludedQuantity() {
    return includedQuantity;
  }

  /**
   * The price of each unit beyond those included, in cents of the currency.
   */
  public long getOverageAmountCents() {
    return overageAmountCents;
  }

  /**
   * The unit (page).
   */
  public String getUnit() {
    return unit;
  }

  /**
   * Whether the charge is meant to stop while your organization's service is suspended. Invoices don't apply it today.
   */
  public boolean getSuspendable() {
    return suspendable;
  }
}
