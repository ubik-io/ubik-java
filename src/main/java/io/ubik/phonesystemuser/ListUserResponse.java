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
package io.ubik.phonesystemuser;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

/** A page of phone system users, or the first matches of a search. */
public final class ListUserResponse {

  @SerializedName("data")
  private List<GetUserResponse> data;
  @SerializedName("total")
  private long total;

  private ListUserResponse() {}

  /**
   * The users of this page.
   */
  public List<GetUserResponse> getData() {
    return data == null ? Collections.emptyList() : Collections.unmodifiableList(data);
  }

  /**
   * How many users match, all pages together.
   */
  public long getTotal() {
    return total;
  }
}
