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

package io.ubik.payment;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** One page of payment methods. */
public final class ListPaymentMethodResponse {

  @SerializedName("data")
  private List<PaymentMethodResponse> data;
  @SerializedName("total")
  private int total;

  private ListPaymentMethodResponse() {}

  /**
   * The page's payment methods; empty when none.
   */
  public List<PaymentMethodResponse> getData() {
    return data == null ? Collections.emptyList() : Collections.unmodifiableList(data);
  }

  /**
   * How many payment methods match, over every page.
   */
  public int getTotal() {
    return total;
  }
}
