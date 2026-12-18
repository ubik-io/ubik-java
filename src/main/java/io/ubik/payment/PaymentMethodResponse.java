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

/** A payment method of the organization. */
public final class PaymentMethodResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("org_id")
  private String orgId;
  @SerializedName("type")
  private String type;
  @SerializedName("is_default")
  private boolean isDefault;
  @SerializedName("credit_card_info")
  private CreditCardInfo creditCardInfo;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;

  private PaymentMethodResponse() {}

  /**
   * The payment method's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's id.
   */
  public String getOrgId() {
    return orgId;
  }

  /**
   * How the organization pays:
   * <ul>
   *   <li>AUTOMATIC_CREDIT_CARD: a card, charged automatically for the invoices when it is the default.
   *   <li>MANUAL: by bank transfer or cheque; nothing is charged automatically when it is the default.
   * </ul>
   *
   * <p>PaymentMethodType.UNRECOGNIZED for a value this library doesn't know; getTypeValue() gives it.
   */
  public PaymentMethodType getType() {
    return PaymentMethodType.fromValue(type);
  }

  /** The type as the API sent it. */
  public String getTypeValue() {
    return type;
  }

  /**
   * true for the organization's default payment method.
   */
  public boolean getIsDefault() {
    return isDefault;
  }

  /**
   * The card's details, for AUTOMATIC_CREDIT_CARD. null for MANUAL, for a card whose details the payment processor doesn't give, and for a card the payment processor no longer has.
   */
  public CreditCardInfo getCreditCardInfo() {
    return creditCardInfo;
  }

  /**
   * When the payment method was added, in milliseconds since 1970-01-01 UTC.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }
}
