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

/** The emergency service provider's answer about an address. */
public final class ValidateEmergencyAddressResponse {

  @SerializedName("valid")
  private boolean valid;
  @SerializedName("message")
  private String message;
  @SerializedName("suggestion")
  private Suggestion suggestion;

  private ValidateEmergencyAddressResponse() {}

  /**
   * true when the provider accepts the address.
   */
  public boolean getValid() {
    return valid;
  }

  /**
   * Why the provider refuses it, in its own words; null when it accepts it.
   */
  public String getMessage() {
    return message;
  }

  /**
   * The correction the provider offers, when it offers one; null otherwise.
   */
  public Suggestion getSuggestion() {
    return suggestion;
  }
}
