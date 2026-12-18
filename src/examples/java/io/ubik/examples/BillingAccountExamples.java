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
import io.ubik.billingaccount.CustomerAccountResponse;
import io.ubik.billingaccount.DocumentDownload;
import io.ubik.billingaccount.EntryResponse;
import io.ubik.billingaccount.Language;

/** The billing account, for the reference pages. */
public final class BillingAccountExamples {

  private BillingAccountExamples() {}

  public static CustomerAccountResponse get(UBIK client) {
    // [START billing-account-get]
    // Amounts are in cents. Positive: your organization owes it; negative: it has that much credit.
    CustomerAccountResponse account = client.billingAccount().get();
    System.out.println(account.getBalanceCents() + " " + account.getCurrency()
        + ", overdue " + account.getOverdueCents());
    // [END billing-account-get]
    return account;
  }

  public static void listEntries(UBIK client) {
    // [START billing-entry-list]
    // The latest first: invoices, payments, credits, credit notes, cancellations. Language.EN: the
    // language of the receipts' status. The pages are fetched as you go.
    for (EntryResponse entry : client.billingAccount().listEntries(Language.EN).iterateAll()) {
      System.out.println(entry.getKind() + " " + entry.getAmountCents() + " -> " + entry.getBalanceAfterCents());
    }
    // [END billing-entry-list]
  }

  public static DocumentDownload paymentProofLink(UBIK client, String entryId) {
    // [START billing-payment-proof-link]
    // entryId: a TRANSFER or CHEQUE entry whose getProof() isn't null. A short-lived link: ask for
    // a new one each time. A proof not ready yet answers 409: try again later.
    DocumentDownload link = client.billingAccount().getPaymentProofLink(entryId);
    System.out.println(link.getDownloadUrl());
    // [END billing-payment-proof-link]
    return link;
  }
}
