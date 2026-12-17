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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/**
 * The totals of the calls to outside numbers, per half-hour (UTC) and per user and phone that
 * placed them, from {@link Cdrs#getOutboundTotals}.
 */
public final class OutboundTotalsResponse {

  @SerializedName("billable_band_list_milli")
  private List<Long> billableBandListMilli;
  @SerializedName("total_list")
  private List<OutboundTotalRow> totalList;
  @SerializedName("user_total_list")
  private List<OutboundResourceRow> userTotalList;
  @SerializedName("phone_total_list")
  private List<OutboundResourceRow> phoneTotalList;

  private OutboundTotalsResponse() {}

  /**
   * The call length bands, by their lower edge in milliseconds, in increasing order. A band holds
   * the lengths from its edge up to the next one; the last band holds every longer call.
   * billable_count_list has one count per band, in this order.
   * <p>Empty when absent.
   */
  public List<Long> getBillableBandListMilli() {
    return billableBandListMilli == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(billableBandListMilli);
  }

  /**
   * One row per half-hour that had calls, oldest first. Empty when the period had no call.
   * <p>Empty when absent.
   */
  public List<OutboundTotalRow> getTotalList() {
    return totalList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(totalList);
  }

  /**
   * The same calls added up per user who placed them, most calls first. Empty when the period had
   * no call, or when none of its calls had a user on its caller side. A call from a phone without a
   * user is in no row.
   * <p>Empty when absent.
   */
  public List<OutboundResourceRow> getUserTotalList() {
    return userTotalList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(userTotalList);
  }

  /**
   * The same calls added up per phone that placed them, most calls first. Empty when the period had
   * no call, or when none of its calls had a phone of your organization on its caller side. A call
   * with no phone of your organization on its caller side is in total_list but in no row.
   * <p>Empty when absent.
   */
  public List<OutboundResourceRow> getPhoneTotalList() {
    return phoneTotalList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(phoneTotalList);
  }
}
