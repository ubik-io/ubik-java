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

/** Your organization's rate for one charge, before taxes. The rate is in one of the three lists, by its kind. */
public final class Rate {

  @SerializedName("version")
  private int version;
  @SerializedName("currency")
  private String currency;
  @SerializedName("billing_period_days")
  private int billingPeriodDays;
  @SerializedName("recurring")
  private List<RecurringRate> recurring;
  @SerializedName("per_unit")
  private List<PerUnitRate> perUnit;
  @SerializedName("metered")
  private List<MeteredRate> metered;

  private Rate() {}

  /**
   * The version of UBIK's price list the rate comes from.
   */
  public int getVersion() {
    return version;
  }

  /**
   * The currency's three-letter code (CAD).
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * How many days the billing period a rate is for lasts.
   */
  public int getBillingPeriodDays() {
    return billingPeriodDays;
  }

  /**
   * A price per billing period, per user, phone number or add-on.
   */
  public List<RecurringRate> getRecurring() {
    return recurring == null ? Collections.emptyList() : Collections.unmodifiableList(recurring);
  }

  /**
   * A price per billing period and per unit, with a minimum quantity.
   */
  public List<PerUnitRate> getPerUnit() {
    return perUnit == null ? Collections.emptyList() : Collections.unmodifiableList(perUnit);
  }

  /**
   * A fee per billing period that includes a quantity, then a price per unit beyond it.
   */
  public List<MeteredRate> getMetered() {
    return metered == null ? Collections.emptyList() : Collections.unmodifiableList(metered);
  }
}
