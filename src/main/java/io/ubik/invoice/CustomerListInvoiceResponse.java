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

/** One page of invoices. */
public final class CustomerListInvoiceResponse {

  @SerializedName("data")
  private List<InvoiceSummary> data;
  @SerializedName("total")
  private int total;

  private CustomerListInvoiceResponse() {}

  /**
   * The page's invoices; empty when none.
   */
  public List<InvoiceSummary> getData() {
    return data == null ? Collections.emptyList() : Collections.unmodifiableList(data);
  }

  /**
   * How many invoices match, over every page.
   */
  public int getTotal() {
    return total;
  }
}
