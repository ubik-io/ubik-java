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

package io.ubik.examples;

import io.ubik.UBIK;
import io.ubik.payment.CreditCardInfo;
import io.ubik.payment.DocumentDownload;
import io.ubik.payment.Language;
import io.ubik.payment.ListedReceipt;
import io.ubik.payment.PaymentMethodResponse;
import io.ubik.payment.PaymentState;

/** The payments, receipts and payment methods, for the reference pages. */
public final class PaymentExamples {

  private PaymentExamples() {}

  public static PaymentState state(UBIK client) {
    // [START billing-payment-state]
    // Whether a card payment needs attention: a declined charge, or one the bank is still processing.
    PaymentState state = client.payments().getState();
    if (state.getDeclinedCharge() != null) {
      System.out.println("declined: " + state.getDeclinedCharge().getDeclineCode());
    }
    if (state.getProcessingCharge() != null) {
      System.out.println("the bank is still processing a payment");
    }
    // [END billing-payment-state]
    return state;
  }

  public static void listReceipts(UBIK client) {
    // [START billing-receipt-list]
    // The pages are fetched as you go.
    for (ListedReceipt receipt : client.payments().listReceipts(Language.EN).iterateAll()) {
      System.out.println(receipt.getReceiptNumber() + " " + receipt.getStatus() + " " + receipt.getEntryId());
    }
    // [END billing-receipt-list]
  }

  public static DocumentDownload receiptPdfLink(UBIK client, String entryId) {
    // [START billing-receipt-pdf-link]
    // entryId: a DONE receipt's getEntryId() (some older card receipts have none). A short-lived
    // link: ask for a new one each time. A PDF still being made answers 409: try again in a few moments.
    DocumentDownload link = client.payments().getReceiptPdfLink(entryId, Language.EN);
    System.out.println(link.getDownloadUrl());
    // [END billing-receipt-pdf-link]
    return link;
  }

  public static void listMethods(UBIK client) {
    // [START billing-payment-method-list]
    // Newest first; the pages are fetched as you go.
    for (PaymentMethodResponse method : client.payments().listPaymentMethods().iterateAll()) {
      System.out.println(method.getType() + (method.getIsDefault() ? " (default)" : ""));
    }
    // [END billing-payment-method-list]
  }

  public static PaymentMethodResponse getMethod(UBIK client, String paymentMethodId) {
    // [START billing-payment-method-get]
    PaymentMethodResponse method = client.payments().getPaymentMethod(paymentMethodId);
    // null for bank transfers and cheques, or when the card's details aren't available.
    CreditCardInfo card = method.getCreditCardInfo();
    if (card != null) {
      System.out.println(card.getBrand() + " ending " + card.getLast4()
          + ", expires " + card.getExpirationMonth() + "/" + card.getExpirationYear());
    }
    // [END billing-payment-method-get]
    return method;
  }
}
