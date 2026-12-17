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

package io.ubik.phonenumber;

import com.google.gson.annotations.SerializedName;

/** The city and province the provider would accept with this postal code. */
public final class Suggestion {

  @SerializedName("city")
  private String city;
  @SerializedName("province_state")
  private String provinceState;

  private Suggestion() {}

  /**
   * The city, as the provider writes it.
   */
  public String getCity() {
    return city;
  }

  /**
   * The province or state code, as the provider writes it.
   */
  public String getProvinceState() {
    return provinceState;
  }
}
