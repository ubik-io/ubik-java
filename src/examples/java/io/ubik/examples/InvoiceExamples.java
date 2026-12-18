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
import io.ubik.cdr.Operator;
import io.ubik.invoice.BillingSchedule;
import io.ubik.invoice.CostHistoryResponse;
import io.ubik.invoice.CostPeriod;
import io.ubik.invoice.CurrentPeriod;
import io.ubik.invoice.DocumentDownload;
import io.ubik.invoice.DocumentResponse;
import io.ubik.invoice.InvoiceResponse;
import io.ubik.invoice.InvoiceStatus;
import io.ubik.invoice.InvoiceSummary;
import io.ubik.invoice.Language;
import io.ubik.invoice.ListInvoiceRequest;
import io.ubik.invoice.Rate;
import io.ubik.invoice.RecurringRate;

/** The invoices, rates and billing periods, for the reference pages. */
public final class InvoiceExamples {

  private InvoiceExamples() {}

  public static void list(UBIK client) {
    // [START billing-invoice-list]
    // The invoices still to pay, the latest issued first; amounts in cents.
    ListInvoiceRequest toPay = ListInvoiceRequest.newBuilder()
        .setStatus(Operator.NOT_EQUAL, InvoiceStatus.PAID)
        .build();
    for (InvoiceSummary invoice : client.invoices().list(toPay).iterateAll()) {
      long owedCents = invoice.getTotalCents() - invoice.getAmountPaidCents();
      System.out.println(invoice.getInvoiceNumber() + ": " + owedCents + " " + invoice.getCurrency());
    }
    // [END billing-invoice-list]
  }

  public static InvoiceResponse get(UBIK client, String invoiceId) {
    // [START billing-invoice-get]
    // Its taxes and lines too; amounts in cents.
    InvoiceResponse invoice = client.invoices().get(invoiceId);
    System.out.println(invoice.getInvoiceNumber() + " " + invoice.getStatus() + " " + invoice.getTotalCents()
        + ", " + invoice.getLineItems().size() + " lines");
    // [END billing-invoice-get]
    return invoice;
  }

  public static DocumentResponse document(UBIK client, String invoiceId) {
    // [START billing-invoice-document]
    // The invoice as a complete HTML page, its fonts and styles inside; dates on it are in UTC.
    DocumentResponse document = client.invoices().getDocument(invoiceId, Language.EN);
    String html = document.getHtml();
    // [END billing-invoice-document]
    System.out.println(html.length());
    return document;
  }

  public static DocumentDownload pdfLink(UBIK client, String invoiceId) {
    // [START billing-invoice-pdf-link]
    // A short-lived link: ask for a new one each time. A PDF still being made answers 409: try
    // again in a few moments. downloadPdf() saves it to a file in one call.
    DocumentDownload link = client.invoices().getPdfLink(invoiceId, Language.EN);
    System.out.println(link.getDownloadUrl());
    // [END billing-invoice-pdf-link]
    return link;
  }

  public static DocumentDownload creditNotePdfLink(UBIK client, String invoiceId, String creditNoteId) {
    // [START billing-credit-note-pdf-link]
    // The two ids come from the credit note's entry in client.billingAccount().listEntries().
    // A short-lived link: ask for a new one each time. A PDF still being made answers 409: try
    // again in a few moments.
    DocumentDownload link = client.invoices().getCreditNotePdfLink(invoiceId, creditNoteId, Language.EN);
    System.out.println(link.getDownloadUrl());
    // [END billing-credit-note-pdf-link]
    return link;
  }

  public static Rate rate(UBIK client) {
    // [START billing-rate-get]
    // Your organization's price for one charge, before taxes, in cents. USER is the charge for each
    // user; the others include BASE_FEE, PHONE_NUMBER, CALL_RECORDING and FAX. The rate is in one
    // of three lists, by its kind: recurring, per unit or metered.
    Rate rate = client.invoices().getRate("USER");
    for (RecurringRate recurring : rate.getRecurring()) {
      System.out.println(recurring.getCode() + ": " + recurring.getAmountCents() + " " + rate.getCurrency()
          + " every " + rate.getBillingPeriodDays() + " days");
    }
    // [END billing-rate-get]
    return rate;
  }

  public static BillingSchedule schedule(UBIK client) {
    // [START billing-schedule-get]
    // Times in milliseconds since 1970-01-01 UTC.
    BillingSchedule schedule = client.invoices().getBillingSchedule();
    System.out.println("next invoice: " + schedule.getNextInvoiceTimestampMilli());
    // [END billing-schedule-get]
    return schedule;
  }

  public static CurrentPeriod currentPeriod(UBIK client) {
    // [START billing-current-period-get]
    // The period the next invoice bills, day by day in this time zone, before taxes: the days gone
    // by, today so far, and a forecast for the days ahead.
    CurrentPeriod period = client.invoices().getCurrentPeriod("America/Toronto");
    System.out.println("so far " + period.getToDateCents() + ", projected "
        + (period.getProjectedCents() - period.getPromotionsCents()) + " " + period.getCurrency());
    // [END billing-current-period-get]
    return period;
  }

  public static CostHistoryResponse costHistory(UBIK client) {
    // [START billing-cost-history-get]
    // Up to 12 billing periods, oldest first, in cents: INVOICED periods give what their invoice
    // billed, by kind of charge; FORECAST periods after them repeat the latest invoice's total.
    CostHistoryResponse history = client.invoices().getCostHistory();
    for (CostPeriod period : history.getPeriods()) {
      System.out.println(period.getPeriodStartTimestampMilli() + " " + period.getKind()
          + ": users " + period.getUsersCents() + ", calls " + period.getCallsCents()
          + ", total " + period.getTotalCents());
    }
    // [END billing-cost-history-get]
    return history;
  }
}
