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

/** Your organization's cost by billing period. */
public final class CostHistoryResponse {

  @SerializedName("currency")
  private String currency;
  @SerializedName("periods")
  private List<CostPeriod> periods;
  @SerializedName("has_previous")
  private boolean hasPrevious;

  private CostHistoryResponse() {}

  /**
   * The currency's three-letter code (CAD); empty when there is no period.
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * The periods, oldest first; 12, fewer once your organization's billing has ended (its invoiced periods only, no forecast), or none.
   */
  public List<CostPeriod> getPeriods() {
    return periods == null ? Collections.emptyList() : Collections.unmodifiableList(periods);
  }

  /**
   * true when an older invoiced period exists before the first one given (ask with a larger offset).
   */
  public boolean getHasPrevious() {
    return hasPrevious;
  }
}
