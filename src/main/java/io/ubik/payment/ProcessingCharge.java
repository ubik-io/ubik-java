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

/** A card charge the bank is processing. */
public final class ProcessingCharge {

  @SerializedName("charge_id")
  private String chargeId;
  @SerializedName("amount_cents")
  private long amountCents;
  @SerializedName("currency")
  private String currency;
  @SerializedName("card_brand")
  private String cardBrand;
  @SerializedName("card_last4")
  private String cardLast4;
  @SerializedName("processing_timestamp_milli")
  private long processingTimestampMilli;

  private ProcessingCharge() {}

  /**
   * The charge's id.
   */
  public String getChargeId() {
    return chargeId;
  }

  /**
   * The amount, in cents of the currency.
   */
  public long getAmountCents() {
    return amountCents;
  }

  /**
   * The currency's three-letter code (CAD).
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * The card's brand, in lower case (visa, mastercard, amex); other values can appear. Empty when unknown.
   */
  public String getCardBrand() {
    return cardBrand;
  }

  /**
   * The card's last 4 digits. Empty when unknown.
   */
  public String getCardLast4() {
    return cardLast4;
  }

  /**
   * When the bank started processing it, in milliseconds since 1970-01-01 UTC.
   */
  public long getProcessingTimestampMilli() {
    return processingTimestampMilli;
  }
}
