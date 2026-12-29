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

import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.ApiResponse;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Transport;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Your organization's invoices, their PDFs and credit notes, and what billing costs: the current
 * period, the billing schedule, the cost history and the rates. Get it with
 * {@code client.invoices()}.
 *
 * <p>The API key needs the right "Billing: Read". A key without it is refused when the client
 * gets its access token, before the call: a {@link UBIKException} with status 400 whose message
 * names {@code invalid_scope}.
 */
public final class Invoices {

  private static final String INVOICE_PATH = "/api/v1/billing/invoice/";

  private final Transport transport;

  /** Internal: get this service with {@code client.invoices()}. */
  public Invoices(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "billing:" + orgId + ":r";
  }

  /**
   * The first page of your organization's invoices, the latest issued first, 100 per page, each
   * with its payment status. Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<InvoiceSummary> list() {
    return list(ListInvoiceRequest.newBuilder().build());
  }

  /**
   * The first page of the invoices the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<InvoiceSummary> list(ListInvoiceRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * One invoice in full: its amounts, taxes and lines, and what has been paid on it.
   *
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when the invoice isn't the organization's or isn't issued
   *     yet
   * @throws UBIKException for any other refusal or a network error
   */
  public InvoiceResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", INVOICE_PATH + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(InvoiceResponse.class);
  }

  /**
   * The invoice as a web page: a complete HTML document with its fonts and styles inside. Dates on
   * it are in UTC.
   *
   * @param language the page's language, FR or EN
   * @throws IllegalArgumentException before sending, when id is empty, "." or "..", or for
   *     UNRECOGNIZED
   * @throws io.ubik.NotFoundException when the invoice isn't the organization's or isn't issued
   *     yet
   * @throws UBIKException for any other refusal or a network error
   */
  public DocumentResponse getDocument(String id, Language language) {
    return document(documentRequest(id, language));
  }

  /**
   * One billing identity's part of the invoice as a web page: its charges and taxes, then their
   * detail.
   *
   * @param language the page's language, FR or EN
   * @param billingIdentityId the id of one of {@link InvoiceResponse#getBillingIdentities()}; empty
   *     for the costs under no billing identity
   * @throws IllegalArgumentException before sending, as {@link #getDocument(String, Language)}
   * @throws io.ubik.NotFoundException as {@link #getDocument(String, Language)}, or when the
   *     invoice has no part under this billing identity
   * @throws UBIKException for any other refusal or a network error
   */
  public DocumentResponse getDocument(String id, Language language, String billingIdentityId) {
    Objects.requireNonNull(billingIdentityId, "billingIdentityId");
    return document(documentRequest(id, language).query("billing_identity_id", billingIdentityId));
  }

  private ApiRequest documentRequest(String id, Language language) {
    String lang = languageValue(language);
    String orgId = transport.getOrgId();
    return ApiRequest.of(
            "GET", INVOICE_PATH + ApiRequest.segment(id, "id") + "/document", readScope(orgId))
        .query("org_id", orgId)
        .query("lang", lang);
  }

  private DocumentResponse document(ApiRequest request) {
    return transport.send(request).check().parse(DocumentResponse.class);
  }

  /**
   * A link to the invoice's PDF. The link is short-lived: ask for a new one each time.
   *
   * @param language the PDF's language, FR or EN
   * @throws IllegalArgumentException before sending, when id is empty, "." or "..", or for
   *     UNRECOGNIZED
   * @throws io.ubik.NotFoundException when the invoice isn't the organization's or isn't issued
   *     yet
   * @throws UBIKException with status 409 when the PDF is still being made (try again in a few
   *     moments); for any other refusal or a network error
   */
  public DocumentDownload getPdfLink(String id, Language language) {
    String lang = languageValue(language);
    String path = INVOICE_PATH + ApiRequest.segment(id, "id") + "/pdf";
    return link(path, lang);
  }

  /**
   * Saves the invoice's PDF to a file, replacing it when it exists, from a new link. The link is
   * asked for first: when it is refused, an existing file is left as it was. When the download
   * itself fails, the file is deleted.
   *
   * @throws io.ubik.NotFoundException as {@link #getPdfLink(String, Language)}
   * @throws UBIKException as {@link #getPdfLink(String, Language)}, or when the download fails
   * @throws IOException when the file can't be created or closed
   */
  public void downloadPdf(String id, Language language, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    save(getPdfLink(id, language), path);
  }

  /**
   * Writes the invoice's PDF to a stream, from a new link. The stream is left open.
   *
   * @throws io.ubik.NotFoundException as {@link #getPdfLink(String, Language)}
   * @throws UBIKException as {@link #getPdfLink(String, Language)}, or when the download fails
   */
  public void downloadPdf(String id, Language language, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.download(getPdfLink(id, language).getDownloadUrl(), out);
  }

  /**
   * A link to a credit note's PDF. The link is short-lived: ask for a new one each time.
   *
   * <p>Both ids come from the credit note's entry in {@code client.billingAccount().listEntries()}
   * ({@code getInvoiceId()} and {@code getCreditNoteId()}). The invoice can be one of your
   * organization's account on UBIK's former platform, which {@link #list()} and
   * {@link #get(String)} don't give.
   *
   * @param language the PDF's language, FR or EN
   * @throws IllegalArgumentException before sending, when an id is empty, "." or "..", or for
   *     UNRECOGNIZED
   * @throws io.ubik.NotFoundException when the credit note isn't the organization's or isn't on
   *     that invoice
   * @throws UBIKException with status 409 when the PDF is still being made (try again in a few
   *     moments); for any other refusal or a network error
   */
  public DocumentDownload getCreditNotePdfLink(String invoiceId, String creditNoteId, Language language) {
    String lang = languageValue(language);
    String path =
        INVOICE_PATH
            + ApiRequest.segment(invoiceId, "invoiceId")
            + "/credit-note/"
            + ApiRequest.segment(creditNoteId, "creditNoteId")
            + "/pdf";
    return link(path, lang);
  }

  /**
   * Saves a credit note's PDF to a file, replacing it when it exists, from a new link. The link is
   * asked for first: when it is refused, an existing file is left as it was. When the download
   * itself fails, the file is deleted.
   *
   * @throws io.ubik.NotFoundException as {@link #getCreditNotePdfLink(String, String, Language)}
   * @throws UBIKException as {@link #getCreditNotePdfLink(String, String, Language)}, or when the
   *     download fails
   * @throws IOException when the file can't be created or closed
   */
  public void downloadCreditNotePdf(String invoiceId, String creditNoteId, Language language, Path path)
      throws IOException {
    Objects.requireNonNull(path, "path");
    save(getCreditNotePdfLink(invoiceId, creditNoteId, language), path);
  }

  /**
   * Writes a credit note's PDF to a stream, from a new link. The stream is left open.
   *
   * @throws io.ubik.NotFoundException as {@link #getCreditNotePdfLink(String, String, Language)}
   * @throws UBIKException as {@link #getCreditNotePdfLink(String, String, Language)}, or when the
   *     download fails
   */
  public void downloadCreditNotePdf(
      String invoiceId, String creditNoteId, Language language, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.download(getCreditNotePdfLink(invoiceId, creditNoteId, language).getDownloadUrl(), out);
  }

  /**
   * The billing period your organization's next invoice bills, day by day, before taxes: the days
   * gone by, today so far, and a forecast for the days ahead. An organization not billed yet gets
   * an empty period.
   *
   * @param timezone the time zone the days are cut in, a time zone database name such as
   *     America/Toronto; the API answers 400 for a name it doesn't know
   * @throws IllegalArgumentException before sending, when timezone is empty
   * @throws UBIKException with status 422 when the period can't be priced (your organization's
   *     billing address or a 9-1-1 address is missing or outside Canada); for any other refusal or a
   *     network error
   */
  public CurrentPeriod getCurrentPeriod(String timezone) {
    Objects.requireNonNull(timezone, "timezone");
    if (timezone.isEmpty()) {
      throw new IllegalArgumentException("timezone can't be empty");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/billing/current-period", readScope(orgId))
                .query("org_id", orgId)
                .query("timezone", timezone))
        .check()
        .parse(CurrentPeriod.class);
  }

  /**
   * Your organization's billing schedule: when billing started, how long a period lasts, the
   * current period, and when the next invoice is made.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public BillingSchedule getBillingSchedule() {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", "/api/v1/billing/schedule", readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(BillingSchedule.class);
  }

  /**
   * Your organization's cost over 12 billing periods, oldest first: what each monthly invoice
   * billed, by kind of charge. An organization with fewer than 12 invoices gets them all, then
   * forecasts at its latest invoice's total; once its billing has ended, it gets its invoices only,
   * with no forecast.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public CostHistoryResponse getCostHistory() {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", "/api/v1/billing/cost-history", readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(CostHistoryResponse.class);
  }

  /**
   * As {@link #getCostHistory()}, going back offset billing periods from the latest invoice's: 0
   * gives the latest 12. Past the first invoice, the first 12 are given.
   * {@link CostHistoryResponse#getHasPrevious()} says whether an older invoiced period exists.
   *
   * @throws IllegalArgumentException before sending, when offset is negative
   * @throws UBIKException for any refusal or a network error
   */
  public CostHistoryResponse getCostHistory(int offset) {
    if (offset < 0) {
      throw new IllegalArgumentException("offset must be 0 or more");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/billing/cost-history", readScope(orgId))
                .query("org_id", orgId)
                .query("offset", Integer.toString(offset)))
        .check()
        .parse(CostHistoryResponse.class);
  }

  /**
   * Your organization's rate for one charge, before taxes.
   *
   * @param code the charge's code, matched exactly, in capitals: BASE_FEE, USER, PHONE_NUMBER,
   *     CALL_RECORDING or FAX; other codes can appear
   * @throws IllegalArgumentException before sending, when code is empty, "." or ".."
   * @throws io.ubik.NotFoundException when no rate has that code
   * @throws UBIKException for any other refusal or a network error
   */
  public Rate getRate(String code) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/billing/rate/" + ApiRequest.segment(code, "code"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(Rate.class);
  }

  private static String languageValue(Language language) {
    Objects.requireNonNull(language, "language");
    if (language == Language.UNRECOGNIZED) {
      throw new IllegalArgumentException("language must be FR or EN");
    }
    return language.getValue();
  }

  private DocumentDownload link(String path, String lang) {
    String orgId = transport.getOrgId();
    ApiResponse response =
        transport.send(
            ApiRequest.of("GET", path, readScope(orgId)).query("org_id", orgId).query("language", lang));
    DocumentDownload link = response.check().parse(DocumentDownload.class);
    if (link.getDownloadUrl() == null || link.getDownloadUrl().isEmpty()) {
      throw new UBIKException(
          "The response has no download_url", response.getStatusCode(), response.getRequestId(), null);
    }
    return link;
  }

  private void save(DocumentDownload link, Path path) throws IOException {
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.download(link.getDownloadUrl(), out);
    } catch (RuntimeException e) { // a UBIKException, or a link the client can't use
      Files.deleteIfExists(path);
      throw e;
    }
  }

  private Page<InvoiceSummary> listPage(ListInvoiceRequest request, int page) {
    String orgId = transport.getOrgId();
    CustomerListInvoiceResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/billing/invoice/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(CustomerListInvoiceResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(request, next));
  }
}
