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

/** The billing period your organization's next invoice bills, day by day, before taxes. */
public final class CurrentPeriod {

  @SerializedName("currency")
  private String currency;
  @SerializedName("period_start_timestamp_milli")
  private long periodStartTimestampMilli;
  @SerializedName("period_end_timestamp_milli")
  private long periodEndTimestampMilli;
  @SerializedName("days")
  private List<PeriodDay> days;
  @SerializedName("changes")
  private List<PeriodChange> changes;
  @SerializedName("to_date_cents")
  private long toDateCents;
  @SerializedName("projected_cents")
  private long projectedCents;
  @SerializedName("promotions_cents")
  private long promotionsCents;
  @SerializedName("fax")
  private PeriodFax fax;

  private CurrentPeriod() {}

  /**
   * The currency's three-letter code (CAD); empty for an empty period.
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * The period's start, in milliseconds since 1970-01-01 UTC.
   */
  public long getPeriodStartTimestampMilli() {
    return periodStartTimestampMilli;
  }

  /**
   * The period's end, excluded, in milliseconds since 1970-01-01 UTC. The next invoice is made then.
   */
  public long getPeriodEndTimestampMilli() {
    return periodEndTimestampMilli;
  }

  /**
   * The period's days, in order. A period starting or ending in the middle of a day has a partial first or last day.
   */
  public List<PeriodDay> getDays() {
    return days == null ? Collections.emptyList() : Collections.unmodifiableList(days);
  }

  /**
   * The users, phone numbers and add-ons added or removed in the period up to now, in order.
   */
  public List<PeriodChange> getChanges() {
    return changes == null ? Collections.emptyList() : Collections.unmodifiableList(changes);
  }

  /**
   * The days gone by and today (its calls so far), plus the fax pages beyond those included so far, in cents of the currency.
   */
  public long getToDateCents() {
    return toDateCents;
  }

  /**
   * Every day of the period, the days ahead forecast, plus the fax pages beyond those included, before promotions, in cents of the currency.
   */
  public long getProjectedCents() {
    return projectedCents;
  }

  /**
   * What your promotions take off projected_cents, as a positive amount, in cents of the currency.
   */
  public long getPromotionsCents() {
    return promotionsCents;
  }

  /**
   * The fax pages not invoiced yet, priced as the next invoice will price them. Zeros (and the unit) when the fax add-on was never on.
   */
  public PeriodFax getFax() {
    return fax;
  }
}
