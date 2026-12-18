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

/** The fax pages not invoiced yet, priced as the next invoice will price them. Zeros (and the unit) when the fax add-on was never on. */
public final class PeriodFax {

  @SerializedName("unit")
  private String unit;
  @SerializedName("quantity")
  private long quantity;
  @SerializedName("included_quantity")
  private long includedQuantity;
  @SerializedName("overage_quantity")
  private long overageQuantity;
  @SerializedName("overage_amount_cents")
  private long overageAmountCents;
  @SerializedName("amount_cents")
  private long amountCents;

  private PeriodFax() {}

  /**
   * The unit, page.
   */
  public String getUnit() {
    return unit;
  }

  /**
   * The pages of every fax not invoiced yet, those of this period so far and late ones of the previous period.
   */
  public long getQuantity() {
    return quantity;
  }

  /**
   * The pages this period includes, for the whole period.
   */
  public long getIncludedQuantity() {
    return includedQuantity;
  }

  /**
   * The pages beyond those included that the next invoice would bill now. A late fax counts against its own period's pages, so this can be more than quantity minus included_quantity.
   */
  public long getOverageQuantity() {
    return overageQuantity;
  }

  /**
   * The price of a page beyond those included, in cents of the currency.
   */
  public long getOverageAmountCents() {
    return overageAmountCents;
  }

  /**
   * overage_quantity times overage_amount_cents.
   */
  public long getAmountCents() {
    return amountCents;
  }
}
