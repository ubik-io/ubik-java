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
 * The totals of the incoming calls from outside numbers, per half-hour (UTC), from
 * {@link Cdrs#getTotals}.
 */
public final class TotalsResponse {

  @SerializedName("wait_band_list_milli")
  private List<Long> waitBandListMilli;
  @SerializedName("callback_delay_band_list_milli")
  private List<Long> callbackDelayBandListMilli;
  @SerializedName("total_list")
  private List<TotalRow> totalList;

  private TotalsResponse() {}

  /**
   * The wait bands, by their lower edge in milliseconds, in increasing order. A band holds the
   * waits from its edge up to the next one; the last band holds every longer wait. wait_count_list
   * and hold_hangup_wait_count_list have one count per band, in this order.
   * <p>Empty when absent.
   */
  public List<Long> getWaitBandListMilli() {
    return waitBandListMilli == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(waitBandListMilli);
  }

  /**
   * The callback delay bands, by their lower edge in milliseconds, in increasing order, as
   * wait_band_list_milli. callback_delay_count_list has one count per band, in this order.
   * <p>Empty when absent.
   */
  public List<Long> getCallbackDelayBandListMilli() {
    return callbackDelayBandListMilli == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(callbackDelayBandListMilli);
  }

  /**
   * One row per half-hour that had calls, oldest first. Empty when the period had no call.
   * <p>Empty when absent.
   */
  public List<TotalRow> getTotalList() {
    return totalList == null
        ? Collections.emptyList()
        : Collections.unmodifiableList(totalList);
  }
}
