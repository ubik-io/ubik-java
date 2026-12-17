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

package io.ubik.contact;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A page of contacts. */
public final class ListContactResponse {

  @SerializedName("data")
  private List<Contact> data;
  @SerializedName("total")
  private long total;

  private ListContactResponse() {}

  /**
   * The contacts of this page.
   */
  public List<Contact> getData() {
    return data == null ? Collections.emptyList() : Collections.unmodifiableList(data);
  }

  /**
   * How many contacts match, all pages together.
   */
  public long getTotal() {
    return total;
  }
}
