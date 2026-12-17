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

package io.ubik.phone;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/** A caller ID. Create one with {@link #of(String, String)} or {@link #anonymous()}. */
public final class ApiCallerId {

  @SerializedName("anonymous")
  private boolean anonymous;
  @SerializedName("name")
  private String name;
  @SerializedName("number")
  private String number;

  private ApiCallerId() {}

  /**
   * A caller ID showing this name and number. The API keeps only letters
   * without accents, digits, spaces and - , . ' in the name (accents removed,
   * other characters dropped), and refuses a name left empty or an empty
   * number.
   *
   * @param name the name shown
   * @param number the number shown: for an internal caller ID, one of your extensions (9 characters
   *     or fewer) or phone numbers in E.164; for an external one, one of your phone numbers in E.164
   */
  public static ApiCallerId of(String name, String number) {
    ApiCallerId callerId = new ApiCallerId();
    callerId.name = Objects.requireNonNull(name, "name");
    callerId.number = Objects.requireNonNull(number, "number");
    return callerId;
  }

  /** A hidden caller ID. */
  public static ApiCallerId anonymous() {
    ApiCallerId callerId = new ApiCallerId();
    callerId.anonymous = true;
    callerId.name = "";
    callerId.number = "";
    return callerId;
  }

  /**
   * true when the caller ID is hidden; its name and number are then "".
   */
  public boolean getAnonymous() {
    return anonymous;
  }

  /**
   * The name shown.
   */
  public String getName() {
    return name;
  }

  /**
   * The number shown.
   */
  public String getNumber() {
    return number;
  }
}
