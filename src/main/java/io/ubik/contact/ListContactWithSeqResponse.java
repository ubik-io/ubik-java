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
import java.util.List;

/** The list's answer, given as a {@link ContactPage}; the search answers {@link ListContactResponse}. */
final class ListContactWithSeqResponse {

  @SerializedName("data")
  List<Contact> data;
  @SerializedName("total")
  long total;
  @SerializedName("seq")
  long seq;

  private ListContactWithSeqResponse() {}
}
