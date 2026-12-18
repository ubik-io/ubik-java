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

/** The receipt of a payment. */
public final class ListedReceipt {

  @SerializedName("receipt_number")
  private String receiptNumber;
  @SerializedName("entry_id")
  private String entryId;
  @SerializedName("charge_id")
  private String chargeId;
  @SerializedName("status")
  private String status;
  @SerializedName("cancelled_timestamp_milli")
  private long cancelledTimestampMilli;

  private ListedReceipt() {}

  /**
   * The receipt's number, as printed on it.
   */
  public String getReceiptNumber() {
    return receiptNumber;
  }

  /**
   * The payment's id, to give to Receipt PDF link. Empty for some older card receipts, whose PDF can't be downloaded with this API until UBIK fills it in.
   */
  public String getEntryId() {
    return entryId;
  }

  /**
   * The card charge's id for a card payment; empty for a bank transfer or a cheque.
   */
  public String getChargeId() {
    return chargeId;
  }

  /**
   * Whether the receipt's PDF in the language asked is ready.
   *
   * <p>ReceiptStatus.UNRECOGNIZED for a value this library doesn't know; getStatusValue() gives it.
   */
  public ReceiptStatus getStatus() {
    return ReceiptStatus.fromValue(status);
  }

  /** The status as the API sent it. */
  public String getStatusValue() {
    return status;
  }

  /**
   * When the receipt was cancelled, in milliseconds since 1970-01-01 UTC; 0 when it isn't cancelled.
   */
  public long getCancelledTimestampMilli() {
    return cancelledTimestampMilli;
  }
}
