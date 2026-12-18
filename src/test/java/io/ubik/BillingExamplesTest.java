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

package io.ubik;

import io.ubik.examples.BillingAccountExamples;
import io.ubik.examples.BillingContactExamples;
import io.ubik.examples.InvoiceExamples;
import io.ubik.examples.PaymentExamples;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The reference pages' examples for the billing account, invoices, payments and billing contacts. */
class BillingExamplesTest extends ReferenceExamplesTestBase {

  static final List<String> IDS =
      List.of(
          "billing-account-get", "billing-entry-list", "billing-invoice-list", "billing-invoice-get",
          "billing-invoice-document", "billing-invoice-pdf-link", "billing-credit-note-pdf-link",
          "billing-payment-state", "billing-payment-proof-link", "billing-receipt-list",
          "billing-receipt-pdf-link", "billing-payment-method-list", "billing-payment-method-get",
          "billing-contact-get", "billing-contact-replace", "billing-rate-get", "billing-schedule-get",
          "billing-current-period-get", "billing-cost-history-get");

  @Override
  List<String> ids() {
    return IDS;
  }

  @Override
  String call(String id) {
    switch (id) {
      case "billing-account-get":
        return "client.billingAccount().get(";
      case "billing-entry-list":
        return "client.billingAccount().listEntries(";
      case "billing-payment-proof-link":
        return "client.billingAccount().getPaymentProofLink(";
      case "billing-invoice-list":
        return "client.invoices().list(";
      case "billing-invoice-get":
        return "client.invoices().get(";
      case "billing-invoice-document":
        return "client.invoices().getDocument(";
      case "billing-invoice-pdf-link":
        return "client.invoices().getPdfLink(";
      case "billing-credit-note-pdf-link":
        return "client.invoices().getCreditNotePdfLink(";
      case "billing-rate-get":
        return "client.invoices().getRate(";
      case "billing-schedule-get":
        return "client.invoices().getBillingSchedule(";
      case "billing-current-period-get":
        return "client.invoices().getCurrentPeriod(";
      case "billing-cost-history-get":
        return "client.invoices().getCostHistory(";
      case "billing-payment-state":
        return "client.payments().getState(";
      case "billing-receipt-list":
        return "client.payments().listReceipts(";
      case "billing-receipt-pdf-link":
        return "client.payments().getReceiptPdfLink(";
      case "billing-payment-method-list":
        return "client.payments().listPaymentMethods(";
      case "billing-payment-method-get":
        return "client.payments().getPaymentMethod(";
      case "billing-contact-get":
        return "client.billingContacts().get(";
      case "billing-contact-replace":
        return "client.billingContacts().replace(";
      default:
        throw new AssertionError("no call for " + id);
    }
  }

  @Test
  void billingAccount() {
    PublicOpenAPI f = PublicOpenAPI.BILLING_ACCOUNT;
    check(f, "GET", "/api/v1/billing/account", "/api/v1/billing/account", () -> BillingAccountExamples.get(client));
    check(f, "POST", "/api/v1/billing/account/entry/list", "/api/v1/billing/account/entry/list",
        () -> BillingAccountExamples.listEntries(client));
    check(f, "GET", "/api/v1/billing/account/payment/{id}/proof", "/api/v1/billing/account/payment/entry-1/proof",
        () -> BillingAccountExamples.paymentProofLink(client, "entry-1"));
  }

  @Test
  void invoices() {
    PublicOpenAPI f = PublicOpenAPI.BILLING_INVOICES;
    String one = "/api/v1/billing/invoice/{invoice_id}";
    check(f, "POST", "/api/v1/billing/invoice/list", "/api/v1/billing/invoice/list", () -> InvoiceExamples.list(client));
    check(f, "GET", one, "/api/v1/billing/invoice/inv-1", () -> InvoiceExamples.get(client, "inv-1"));
    check(f, "GET", one + "/document", "/api/v1/billing/invoice/inv-2/document",
        () -> InvoiceExamples.document(client, "inv-2"));
    check(f, "GET", one + "/pdf", "/api/v1/billing/invoice/inv-3/pdf", () -> InvoiceExamples.pdfLink(client, "inv-3"));
    check(f, "GET", one + "/credit-note/{credit_note_id}/pdf", "/api/v1/billing/invoice/inv-4/credit-note/cn-1/pdf",
        () -> InvoiceExamples.creditNotePdfLink(client, "inv-4", "cn-1"));
    check(f, "GET", "/api/v1/billing/rate/{code}", "/api/v1/billing/rate/USER", () -> InvoiceExamples.rate(client));
    check(f, "GET", "/api/v1/billing/schedule", "/api/v1/billing/schedule", () -> InvoiceExamples.schedule(client));
    check(f, "GET", "/api/v1/billing/current-period", "/api/v1/billing/current-period",
        () -> InvoiceExamples.currentPeriod(client));
    check(f, "GET", "/api/v1/billing/cost-history", "/api/v1/billing/cost-history",
        () -> InvoiceExamples.costHistory(client));
  }

  @Test
  void payments() {
    PublicOpenAPI f = PublicOpenAPI.BILLING_PAYMENTS;
    check(f, "GET", "/api/v1/billing/payment/state", "/api/v1/billing/payment/state", () -> PaymentExamples.state(client));
    check(f, "POST", "/api/v1/billing/payment/receipt/list", "/api/v1/billing/payment/receipt/list",
        () -> PaymentExamples.listReceipts(client));
    check(f, "GET", "/api/v1/billing/payment/receipt/{id}/pdf", "/api/v1/billing/payment/receipt/entry-2/pdf",
        () -> PaymentExamples.receiptPdfLink(client, "entry-2"));
    check(f, "POST", "/api/v1/billing/payment-method/list", "/api/v1/billing/payment-method/list",
        () -> PaymentExamples.listMethods(client));
    check(f, "GET", "/api/v1/billing/payment-method/{id}", "/api/v1/billing/payment-method/pm-1",
        () -> PaymentExamples.getMethod(client, "pm-1"));
  }

  @Test
  void billingContacts() {
    PublicOpenAPI f = PublicOpenAPI.BILLING_CONTACTS;
    String template = "/api/v1/billing/notification/contact/{org_id}";
    String path = "/api/v1/billing/notification/contact/" + TestKeys.ORG_ID;
    check(f, "GET", template, path, () -> BillingContactExamples.get(client));
    check(f, "PUT", template, path, () -> BillingContactExamples.replace(client));
  }
}
