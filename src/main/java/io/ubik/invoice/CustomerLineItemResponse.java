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

/** One line of an invoice. */
public final class CustomerLineItemResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("kind")
  private String kind;
  @SerializedName("line_type")
  private String lineType;
  @SerializedName("description")
  private String description;
  @SerializedName("quantity")
  private long quantity;
  @SerializedName("unit")
  private String unit;
  @SerializedName("amount_cents")
  private long amountCents;
  @SerializedName("source_ref")
  private String sourceRef;
  @SerializedName("tax_jurisdiction")
  private String taxJurisdiction;

  private CustomerLineItemResponse() {}

  /**
   * The line's id.
   */
  public String getId() {
    return id;
  }

  /**
   * What the line does to the total.
   *
   * <p>InvoiceLineKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public InvoiceLineKind getKind() {
    return InvoiceLineKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * What the line is for:
   * <ul>
   *   <li>BASE_FEE: the monthly base fee.
   *   <li>USER: a user.
   *   <li>PHONE_NUMBER: a phone number.
   *   <li>CALL_RECORDING: a user's call recording add-on.
   *   <li>FAX: the fax add-on (unit millisecond), or its pages beyond those included (unit page).
   *   <li>CALL_OUTGOING: outgoing calls, grouped by the country and kind of number they are priced at.
   *   <li>CALL_TOLLFREE: calls received on your toll-free numbers, grouped the same way.
   *   <li>DISCOUNT: a promotion on the charges as a whole. A promotion on one user, phone number or call recording add-on has that line's type (USER, PHONE_NUMBER, CALL_RECORDING). Other values can appear.
   * </ul>
   */
  public String getLineType() {
    return lineType;
  }

  /**
   * The line's label, which depends on its type:
   * <ul>
   *   <li>USER, CALL_RECORDING: the user's name.
   *   <li>PHONE_NUMBER: the phone number.
   *   <li>FAX: your organization's name for the add-on; empty for the extra pages.
   *   <li>CALL_OUTGOING, CALL_TOLLFREE: the country code and kind of number the calls are priced at (CA LANDLINE, US MOBILE, CA TOLL_FREE_OUTGOING, CA TOLL_FREE_INCOMING).
   *   <li>BASE_FEE, DISCOUNT: empty.
   *   <li>A promotion on one user, phone number or call recording add-on (kind REDUCTION): that user's or phone number's id.
   * </ul>
   */
  public String getDescription() {
    return description;
  }

  /**
   * How much is billed, in unit.
   */
  public long getQuantity() {
    return quantity;
  }

  /**
   * The quantity's unit:
   * <ul>
   *   <li>millisecond: the time a user, phone number, add-on or the base fee was active in the period (a 30-day period is 2592000000).
   *   <li>minute: call minutes.
   *   <li>page: fax pages.
   *   <li>promotion: a promotion (quantity 1).
   * </ul>
   */
  public String getUnit() {
    return unit;
  }

  /**
   * The line's amount before taxes, in cents of the currency; negative for a promotion.
   */
  public long getAmountCents() {
    return amountCents;
  }

  /**
   * What the line bills, which depends on its type:
   * <ul>
   *   <li>BASE_FEE, FAX: your organization's id.
   *   <li>USER, CALL_RECORDING: the user's id.
   *   <li>PHONE_NUMBER: the phone number's id.
   *   <li>CALL_OUTGOING, CALL_TOLLFREE: the country code and kind of number, joined by a colon (CA:LANDLINE).
   *   <li>A promotion (kind REDUCTION): the promotion's id.
   * </ul>
   */
  public String getSourceRef() {
    return sourceRef;
  }

  /**
   * The province or territory whose taxes apply to the line (QC, ON). Can be empty on an early invoice's lines.
   */
  public String getTaxJurisdiction() {
    return taxJurisdiction;
  }
}
