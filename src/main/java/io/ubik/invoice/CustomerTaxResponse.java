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

package io.ubik.invoice;

import com.google.gson.annotations.SerializedName;

/** One tax of an invoice. */
public final class CustomerTaxResponse {

  @SerializedName("code")
  private String code;
  @SerializedName("jurisdiction")
  private String jurisdiction;
  @SerializedName("type")
  private String type;
  @SerializedName("basis")
  private String basis;
  @SerializedName("registration_number")
  private String registrationNumber;
  @SerializedName("rate_per_100k")
  private long ratePer100k;
  @SerializedName("base_cents")
  private long baseCents;
  @SerializedName("unit_amount_cents")
  private long unitAmountCents;
  @SerializedName("quantity")
  private long quantity;
  @SerializedName("amount_cents")
  private long amountCents;

  private CustomerTaxResponse() {}

  /**
   * The tax's code (CA_GST, CA_HST_ON, CA_QST_QC, CA_E911_QC); other codes can appear.
   */
  public String getCode() {
    return code;
  }

  /**
   * The province or territory the tax is for (QC, ON).
   */
  public String getJurisdiction() {
    return jurisdiction;
  }

  /**
   * The kind of tax (GST, HST, QST, PST, E911_MUNICIPAL_TAX); other kinds can appear.
   */
  public String getType() {
    return type;
  }

  /**
   * How the tax is computed.
   *
   * <p>InvoiceTaxBasis.UNRECOGNIZED for a value this library doesn't know; getBasisValue() gives it.
   */
  public InvoiceTaxBasis getBasis() {
    return InvoiceTaxBasis.fromValue(basis);
  }

  /** The basis as the API sent it. */
  public String getBasisValue() {
    return basis;
  }

  /**
   * UBIK's registration number for this tax, as printed on the invoice; empty when it has none (9-1-1 fees).
   */
  public String getRegistrationNumber() {
    return registrationNumber;
  }

  /**
   * For PERCENTAGE, the rate in hundred-thousandths (5000 is 5 %); 0 for PER_UNIT.
   */
  public long getRatePer100k() {
    return ratePer100k;
  }

  /**
   * For PERCENTAGE, the amount taxed, in cents of the currency; 0 for PER_UNIT.
   */
  public long getBaseCents() {
    return baseCents;
  }

  /**
   * For PER_UNIT, the fee per unit, in cents of the currency; 0 for PERCENTAGE.
   */
  public long getUnitAmountCents() {
    return unitAmountCents;
  }

  /**
   * For PER_UNIT, how many units (phone numbers); 0 for PERCENTAGE.
   */
  public long getQuantity() {
    return quantity;
  }

  /**
   * The tax, in cents of the currency.
   */
  public long getAmountCents() {
    return amountCents;
  }
}
