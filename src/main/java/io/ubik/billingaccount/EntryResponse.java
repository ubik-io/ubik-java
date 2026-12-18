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

package io.ubik.billingaccount;

import com.google.gson.annotations.SerializedName;

/** One entry of the account, with the balance after it. */
public final class EntryResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("kind")
  private String kind;
  @SerializedName("occurred_timestamp_milli")
  private long occurredTimestampMilli;
  @SerializedName("created_timestamp_milli")
  private long createdTimestampMilli;
  @SerializedName("amount_cents")
  private long amountCents;
  @SerializedName("balance_after_cents")
  private long balanceAfterCents;
  @SerializedName("invoice_id")
  private String invoiceId;
  @SerializedName("invoice_number")
  private String invoiceNumber;
  @SerializedName("invoice_kind")
  private String invoiceKind;
  @SerializedName("credit_note_id")
  private String creditNoteId;
  @SerializedName("credit_note_number")
  private String creditNoteNumber;
  @SerializedName("charge_id")
  private String chargeId;
  @SerializedName("card_brand")
  private String cardBrand;
  @SerializedName("card_last4")
  private String cardLast4;
  @SerializedName("reference")
  private String reference;
  @SerializedName("cancelled_entry_id")
  private String cancelledEntryId;
  @SerializedName("receipt")
  private PaymentReceipt receipt;
  @SerializedName("proof")
  private PaymentProof proof;
  @SerializedName("line_type")
  private String lineType;
  @SerializedName("cancellation")
  private PaymentCancellation cancellation;
  @SerializedName("cancelled_entry")
  private CancelledEntry cancelledEntry;

  private EntryResponse() {}

  /**
   * The entry's id. For a TRANSFER or a CHEQUE, it is the id {@link BillingAccount#getPaymentProofLink(String)} takes.
   */
  public String getId() {
    return id;
  }

  /**
   * What the entry is.
   *
   * <p>CustomerKind.UNRECOGNIZED for a value this library doesn't know; getKindValue() gives it.
   */
  public CustomerKind getKind() {
    return CustomerKind.fromValue(kind);
  }

  /** The kind as the API sent it. */
  public String getKindValue() {
    return kind;
  }

  /**
   * When it happened, in milliseconds since 1970-01-01 UTC: an invoice's or a credit note's issue, a card payment's charge, the day a bank transfer or a cheque reached UBIK's bank account, or when UBIK recorded the other entries.
   */
  public long getOccurredTimestampMilli() {
    return occurredTimestampMilli;
  }

  /**
   * When the entry was recorded on the account, in milliseconds since 1970-01-01 UTC. It decides which entries count in the balance at a moment; it can be later than the occurred time.
   */
  public long getCreatedTimestampMilli() {
    return createdTimestampMilli;
  }

  /**
   * The amount, in cents. Positive, it adds to what your organization owes; negative, it pays or credits it.
   */
  public long getAmountCents() {
    return amountCents;
  }

  /**
   * The account's balance just after this entry, in cents.
   */
  public long getBalanceAfterCents() {
    return balanceAfterCents;
  }

  /**
   * On an INVOICE, the invoice's id; on a CREDIT_NOTE, the id of the invoice it corrects. Empty otherwise.
   */
  public String getInvoiceId() {
    return invoiceId;
  }

  /**
   * On an INVOICE, its number; on a CREDIT_NOTE, the number of the invoice it corrects. Empty otherwise.
   */
  public String getInvoiceNumber() {
    return invoiceNumber;
  }

  /**
   * On an INVOICE, what it bills; UNSPECIFIED on every other entry.
   *
   * <p>InvoiceKind.UNRECOGNIZED for a value this library doesn't know; getInvoiceKindValue() gives it.
   */
  public InvoiceKind getInvoiceKind() {
    return InvoiceKind.fromValue(invoiceKind);
  }

  /** The invoiceKind as the API sent it. */
  public String getInvoiceKindValue() {
    return invoiceKind;
  }

  /**
   * On a CREDIT_NOTE, the credit note's id, to get its PDF with the invoice id. Empty otherwise.
   */
  public String getCreditNoteId() {
    return creditNoteId;
  }

  /**
   * On a CREDIT_NOTE, the credit note's number. Empty otherwise.
   */
  public String getCreditNoteNumber() {
    return creditNoteNumber;
  }

  /**
   * On a CARD_PAYMENT or a DEPOSIT, the card charge's id. Empty otherwise, and on a card payment made on UBIK's former platform.
   */
  public String getChargeId() {
    return chargeId;
  }

  /**
   * On a CARD_PAYMENT or a DEPOSIT, the card's brand, in lower case (visa, mastercard, amex); other values can appear. Empty otherwise, or when unknown.
   */
  public String getCardBrand() {
    return cardBrand;
  }

  /**
   * On a CARD_PAYMENT or a DEPOSIT, the card's last 4 digits. Empty otherwise, or when unknown.
   */
  public String getCardLast4() {
    return cardLast4;
  }

  /**
   * What identifies the entry outside the account: an invoice's or a credit note's number, the card processor's reference of a charge, a transfer's or a cheque's reference as UBIK recorded it, or the former platform's account number. Empty on the other kinds.
   */
  public String getReference() {
    return reference;
  }

  /**
   * On a PAYMENT_CANCELLATION or a CREDIT_CANCELLATION, the id of the entry it cancels. Empty otherwise.
   */
  public String getCancelledEntryId() {
    return cancelledEntryId;
  }

  /**
   * On a CARD_PAYMENT, a DEPOSIT, a TRANSFER or a CHEQUE, its receipt; null on the other kinds and on a payment without a receipt.
   */
  public PaymentReceipt getReceipt() {
    return receipt;
  }

  /**
   * On a TRANSFER or a CHEQUE, its proof; null on the other kinds, on a payment UBIK has no proof for, and on a cancelled payment.
   */
  public PaymentProof getProof() {
    return proof;
  }

  /**
   * On a TRANSFER or a CHEQUE, how the money reached UBIK's bank account; UNSPECIFIED otherwise, and on a payment UBIK recorded without its bank line.
   *
   * <p>CustomerLineType.UNRECOGNIZED for a value this library doesn't know; getLineTypeValue() gives it.
   */
  public CustomerLineType getLineType() {
    return CustomerLineType.fromValue(lineType);
  }

  /** The lineType as the API sent it. */
  public String getLineTypeValue() {
    return lineType;
  }

  /**
   * On a TRANSFER, a CHEQUE or a CREDIT that was cancelled, its cancellation, whatever page it is on; null otherwise.
   */
  public PaymentCancellation getCancellation() {
    return cancellation;
  }

  /**
   * On a PAYMENT_CANCELLATION or a CREDIT_CANCELLATION, the entry it cancels, whatever page it is on; null otherwise.
   */
  public CancelledEntry getCancelledEntry() {
    return cancelledEntry;
  }
}
