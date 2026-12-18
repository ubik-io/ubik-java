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

/** A price per billing period and per unit. */
public final class PerUnitRate {

  @SerializedName("code")
  private String code;
  @SerializedName("amount_cents")
  private long amountCents;
  @SerializedName("min_quantity")
  private long minQuantity;
  @SerializedName("unit")
  private String unit;
  @SerializedName("suspendable")
  private boolean suspendable;

  private PerUnitRate() {}

  /**
   * The charge's code, as asked.
   */
  public String getCode() {
    return code;
  }

  /**
   * The price per unit for a whole billing period, in cents of the currency.
   */
  public long getAmountCents() {
    return amountCents;
  }

  /**
   * The fewest units billed.
   */
  public long getMinQuantity() {
    return minQuantity;
  }

  /**
   * The unit (channel).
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
