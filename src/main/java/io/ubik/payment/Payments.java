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
 * Your organization's payments: whether its card payments need attention, the receipts of its
 * payments, and its payment methods. Get it with {@code client.payments()}.
 *
 * <p>The API key needs the right "Billing: Read". A key without it is refused when the client
 * gets its access token, before the call: a {@link UBIKException} with status 400 whose message
 * names {@code invalid_scope}.
 */
public final class Payments {

  private final Transport transport;

  /** Internal: get this service with {@code client.payments()}. */
  public Payments(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "billing:" + orgId + ":r";
  }

  /**
   * Whether your organization's card payments need attention: its latest card charge when it was
   * declined or waits for the cardholder's authentication, and a card charge the bank is still
   * processing. Each is null when there is none.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public PaymentState getState() {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", "/api/v1/billing/payment/state", readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(PaymentState.class);
  }

  /**
   * The first page of the receipts of your organization's payments (card payments, bank transfers
   * and cheques), by when they were made, oldest first, 100 per page, each with whether its PDF in
   * this language is ready. Use {@link Page#iterateAll()} for every page.
   *
   * @param language the language of the PDFs whose status is given, FR or EN
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal or a network error
   */
  public Page<ListedReceipt> listReceipts(Language language) {
    return listReceipts(language, ListReceiptRequest.newBuilder().build());
  }

  /**
   * The first page of the receipts the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @param language the language of the PDFs whose status is given, FR or EN
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<ListedReceipt> listReceipts(Language language, ListReceiptRequest request) {
    languageValue(language);
    Objects.requireNonNull(request, "request");
    return receiptPage(language, request, request.getPage());
  }

  /**
   * A link to the PDF of a payment's receipt; a cancelled receipt's PDF is its cancelled version.
   * The link is short-lived: ask for a new one each time.
   *
   * @param id the payment's id ({@link ListedReceipt#getEntryId()}). It is empty on some older card
   *     receipts, whose PDF this API can't give yet.
   * @param language the PDF's language, FR or EN
   * @throws IllegalArgumentException before sending, when id is empty, "." or "..", or for
   *     UNRECOGNIZED
   * @throws io.ubik.NotFoundException when your organization has no receipt for this payment
   * @throws UBIKException with status 409 when the PDF in this language is still being made (the
   *     list shows it PROCESSING; try again in a few moments); for any other refusal or a network
   *     error
   */
  public DocumentDownload getReceiptPdfLink(String id, Language language) {
    String lang = languageValue(language);
    String path = "/api/v1/billing/payment/receipt/" + ApiRequest.segment(id, "id") + "/pdf";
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

  /**
   * Saves the receipt's PDF to a file, replacing it when it exists, from a new link. The link is
   * asked for first: when it is refused, an existing file is left as it was. When the download
   * itself fails, the file is deleted.
   *
   * @throws io.ubik.NotFoundException as {@link #getReceiptPdfLink(String, Language)}
   * @throws UBIKException as {@link #getReceiptPdfLink(String, Language)}, or when the download
   *     fails
   * @throws IOException when the file can't be created or closed
   */
  public void downloadReceiptPdf(String id, Language language, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    DocumentDownload link = getReceiptPdfLink(id, language);
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.download(link.getDownloadUrl(), out);
    } catch (RuntimeException e) { // a UBIKException, or a link the client can't use
      Files.deleteIfExists(path);
      throw e;
    }
  }

  /**
   * Writes the receipt's PDF to a stream, from a new link. The stream is left open.
   *
   * @throws io.ubik.NotFoundException as {@link #getReceiptPdfLink(String, Language)}
   * @throws UBIKException as {@link #getReceiptPdfLink(String, Language)}, or when the download
   *     fails
   */
  public void downloadReceiptPdf(String id, Language language, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.download(getReceiptPdfLink(id, language).getDownloadUrl(), out);
  }

  /**
   * The first page of your organization's payment methods, newest first, 100 per page. A card
   * gives its brand, last 4 digits and expiry date, never its number. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public Page<PaymentMethodResponse> listPaymentMethods() {
    return listPaymentMethods(ListPaymentMethodRequest.newBuilder().build());
  }

  /**
   * The first page of the payment methods the request selects, in its order. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<PaymentMethodResponse> listPaymentMethods(ListPaymentMethodRequest request) {
    Objects.requireNonNull(request, "request");
    return paymentMethodPage(request, request.getPage());
  }

  /**
   * One of your organization's payment methods. A card gives its brand, last 4 digits and expiry
   * date, never its number.
   *
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when your organization has no payment method with this id
   * @throws UBIKException for any other refusal or a network error
   */
  public PaymentMethodResponse getPaymentMethod(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of(
                    "GET", "/api/v1/billing/payment-method/" + ApiRequest.segment(id, "id"), readScope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(PaymentMethodResponse.class);
  }

  private static String languageValue(Language language) {
    Objects.requireNonNull(language, "language");
    if (language == Language.UNRECOGNIZED) {
      throw new IllegalArgumentException("language must be FR or EN");
    }
    return language.getValue();
  }

  private Page<ListedReceipt> receiptPage(Language language, ListReceiptRequest request, int page) {
    String orgId = transport.getOrgId();
    ListReceiptResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/billing/payment/receipt/list", readScope(orgId))
                    .json(request.toJson(orgId, language, page)))
            .check()
            .parse(ListReceiptResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(),
        next -> receiptPage(language, request, next));
  }

  private Page<PaymentMethodResponse> paymentMethodPage(ListPaymentMethodRequest request, int page) {
    String orgId = transport.getOrgId();
    ListPaymentMethodResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/billing/payment-method/list", readScope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListPaymentMethodResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> paymentMethodPage(request, next));
  }
}
