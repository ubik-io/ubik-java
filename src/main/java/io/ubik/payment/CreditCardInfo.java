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

/** A card's details, never its number. */
public final class CreditCardInfo {

  @SerializedName("brand")
  private String brand;
  @SerializedName("last4")
  private String last4;
  @SerializedName("expiration_month")
  private int expirationMonth;
  @SerializedName("expiration_year")
  private int expirationYear;

  private CreditCardInfo() {}

  /**
   * The card's brand, as the payment processor names it, usually in lower case (visa, mastercard, amex); some older cards give Visa, MasterCard or American Express. Other values can appear.
   */
  public String getBrand() {
    return brand;
  }

  /**
   * The card's last 4 digits.
   */
  public String getLast4() {
    return last4;
  }

  /**
   * The expiry month, 1 to 12.
   */
  public int getExpirationMonth() {
    return expirationMonth;
  }

  /**
   * The expiry year, four digits (2028).
   */
  public int getExpirationYear() {
    return expirationYear;
  }
}
