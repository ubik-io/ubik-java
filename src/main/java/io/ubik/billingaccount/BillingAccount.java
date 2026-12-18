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
 * Your organization's billing account: its balance, its entries (invoices, payments, credits,
 * credit notes, cancellations) and the proofs of its bank transfers and cheques. Get it with
 * {@code client.billingAccount()}.
 *
 * <p>The API key needs the right "Billing: Read". A key without it is refused when the client
 * gets its access token, before the call: a {@link UBIKException} with status 400 whose message
 * names {@code invalid_scope}.
 */
public final class BillingAccount {

  private final Transport transport;

  /** Internal: get this service with {@code client.billingAccount()}. */
  public BillingAccount(Transport transport) {
    this.transport = transport;
  }

  private static String readScope(String orgId) {
    return "billing:" + orgId + ":r";
  }

  /**
   * The account now: its balance and the overdue part of it, and the account of UBIK's former
   * platform that moved to your organization, if any. A positive balance is owed by your
   * organization; a negative one is its credit.
   *
   * @throws UBIKException for any refusal or a network error
   */
  public CustomerAccountResponse get() {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", "/api/v1/billing/account", readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(CustomerAccountResponse.class);
  }

  /**
   * The account as it stood at a moment: only the entries recorded up to it count. A future
   * moment foresees nothing: the balance is today's.
   *
   * @param asOfTimestampMilli the moment, in milliseconds since 1970-01-01 UTC; 0 means now
   * @throws IllegalArgumentException before sending, when negative
   * @throws UBIKException for any refusal or a network error
   */
  public CustomerAccountResponse get(long asOfTimestampMilli) {
    if (asOfTimestampMilli < 0) {
      throw new IllegalArgumentException("asOfTimestampMilli must be 0 or more");
    }
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/billing/account", readScope(orgId))
                .query("org_id", orgId)
                .query("as_of_timestamp_milli", Long.toString(asOfTimestampMilli)))
        .check()
        .parse(CustomerAccountResponse.class);
  }

  /**
   * The first page of the account's entries, the latest first, 100 per page. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @param language the language of the receipts' status, FR or EN
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal or a network error
   */
  public Page<EntryResponse> listEntries(Language language) {
    return listEntries(language, ListEntriesRequest.newBuilder().build());
  }

  /**
   * The first page of the entries the request selects, in its order, each with the balance after
   * it. Payments come with their receipt and, for a bank transfer or a cheque, their proof. Use
   * {@link Page#iterateAll()} for every page.
   *
   * @param language the language of the receipts' status, FR or EN
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal (400 names the cause) or a network error
   */
  public Page<EntryResponse> listEntries(Language language, ListEntriesRequest request) {
    Objects.requireNonNull(language, "language");
    Objects.requireNonNull(request, "request");
    if (language == Language.UNRECOGNIZED) {
      throw new IllegalArgumentException("language must be FR or EN");
    }
    return listPage(language, request, request.getPage());
  }

  /**
   * A link to the proof of a bank transfer or a cheque: the payment notice (PDF), or else the
   * cheque's photo (JPEG). The link is short-lived: ask for a new one each time.
   *
   * @param id the payment's entry id ({@link EntryResponse#getId()}), not the proof's id
   * @throws IllegalArgumentException before sending, when id is empty, "." or ".."
   * @throws io.ubik.NotFoundException when the entry isn't the organization's, isn't a bank
   *     transfer or a cheque, or has no proof (none received, or the payment was cancelled)
   * @throws UBIKException with status 409 when the proof isn't ready yet (try again later); with
   *     status 500 also when the proof's file was refused by its check, for good; for any other
   *     refusal or a network error
   */
  public DocumentDownload getPaymentProofLink(String id) {
    String orgId = transport.getOrgId();
    ApiResponse response =
        transport.send(
            ApiRequest.of(
                    "GET",
                    "/api/v1/billing/account/payment/" + ApiRequest.segment(id, "id") + "/proof",
                    readScope(orgId))
                .query("org_id", orgId));
    DocumentDownload link = response.check().parse(DocumentDownload.class);
    if (link.getDownloadUrl() == null || link.getDownloadUrl().isEmpty()) {
      throw new UBIKException(
          "The response has no download_url", response.getStatusCode(), response.getRequestId(), null);
    }
    return link;
  }

  /**
   * Saves the payment's proof (PDF or JPEG) to a file, replacing it when it exists, from a new
   * link. The link is asked for first: when it is refused, an existing file is left as it was.
   * When the download itself fails, the file is deleted.
   *
   * @throws io.ubik.NotFoundException as {@link #getPaymentProofLink(String)}
   * @throws UBIKException as {@link #getPaymentProofLink(String)}, or when the download fails
   * @throws IOException when the file can't be created or closed
   */
  public void downloadPaymentProof(String id, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    DocumentDownload link = getPaymentProofLink(id);
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.download(link.getDownloadUrl(), out);
    } catch (RuntimeException e) { // a UBIKException, or a link the client can't use
      Files.deleteIfExists(path);
      throw e;
    }
  }

  /**
   * Writes the payment's proof (PDF or JPEG) to a stream, from a new link. The stream is left
   * open.
   *
   * @throws io.ubik.NotFoundException as {@link #getPaymentProofLink(String)}
   * @throws UBIKException as {@link #getPaymentProofLink(String)}, or when the download fails
   */
  public void downloadPaymentProof(String id, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.download(getPaymentProofLink(id).getDownloadUrl(), out);
  }

  private Page<EntryResponse> listPage(Language language, ListEntriesRequest request, int page) {
    String orgId = transport.getOrgId();
    CustomerListEntriesResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/billing/account/entry/list", readScope(orgId))
                    .json(request.toJson(orgId, language, page)))
            .check()
            .parse(CustomerListEntriesResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(language, request, next));
  }
}
