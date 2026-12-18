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

/** A card charge the bank declined, or that waits for the cardholder's authentication. */
public final class DeclinedCharge {

  @SerializedName("charge_id")
  private String chargeId;
  @SerializedName("trigger_kind")
  private String triggerKind;
  @SerializedName("trigger_ref")
  private String triggerRef;
  @SerializedName("amount_cents")
  private long amountCents;
  @SerializedName("currency")
  private String currency;
  @SerializedName("decline_code")
  private String declineCode;
  @SerializedName("card_brand")
  private String cardBrand;
  @SerializedName("card_last4")
  private String cardLast4;
  @SerializedName("declined_timestamp_milli")
  private long declinedTimestampMilli;

  private DeclinedCharge() {}

  /**
   * The charge's id.
   */
  public String getChargeId() {
    return chargeId;
  }

  /**
   * What started the charge.
   *
   * <p>TriggerKind.UNRECOGNIZED for a value this library doesn't know; getTriggerKindValue() gives it.
   */
  public TriggerKind getTriggerKind() {
    return TriggerKind.fromValue(triggerKind);
  }

  /** The triggerKind as the API sent it. */
  public String getTriggerKindValue() {
    return triggerKind;
  }

  /**
   * The invoice's id for INVOICE_RECORDED, the order's id for EQUIPMENT_ORDER; for the other kinds, an opaque reference, possibly empty.
   */
  public String getTriggerRef() {
    return triggerRef;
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
   * Why the card was declined, as the payment processor gives it (insufficient_funds, authentication_required); other values can appear. Empty when none was given.
   */
  public String getDeclineCode() {
    return declineCode;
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
   * When the charge was declined, in milliseconds since 1970-01-01 UTC.
   */
  public long getDeclinedTimestampMilli() {
    return declinedTimestampMilli;
  }
}
