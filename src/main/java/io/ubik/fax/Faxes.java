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

package io.ubik.fax;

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
 * The organization's faxes, sent and received. Get it with {@code client.faxes()}.
 *
 * <p>The API key needs the right "Fax: Read". A key without it is refused when the client gets
 * its access token, before the call: a {@link UBIKException} with status 400 whose message names
 * {@code invalid_scope}. An API key can't send a fax.
 */
public final class Faxes {

  private final Transport transport;

  /** Internal: get this service with {@code client.faxes()}. */
  public Faxes(Transport transport) {
    this.transport = transport;
  }

  /** login names who sent each fax (sent_by_user); every API key has it. */
  private static String readScope(String orgId) {
    return "login:" + orgId + ":rw fax:" + orgId + ":r";
  }

  /**
   * The first page of the faxes sent or received in the last 31 days, newest first, 100 per
   * page. A received fax is listed once fully received. Use {@link Page#iterateAll()} for every
   * page.
   *
   * @param direction SENT or RECEIVED
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal or a network error
   */
  public Page<FaxResponse> list(Direction direction) {
    return list(direction, ListFaxRequest.newBuilder().build());
  }

  /**
   * The first page of the faxes the request selects, in its order. A received fax is listed once
   * fully received. Use {@link Page#iterateAll()} for every page.
   *
   * @param direction SENT or RECEIVED
   * @throws IllegalArgumentException before sending, for UNRECOGNIZED
   * @throws UBIKException for any refusal (400 names the cause, such as a period over 93 days)
   *     or a network error
   */
  public Page<FaxResponse> list(Direction direction, ListFaxRequest request) {
    Objects.requireNonNull(direction, "direction");
    Objects.requireNonNull(request, "request");
    if (direction == Direction.UNRECOGNIZED) {
      throw new IllegalArgumentException("direction must be SENT or RECEIVED");
    }
    return listPage(direction, request, request.getPage());
  }

  /**
   * One fax.
   *
   * @throws io.ubik.NotFoundException when the fax isn't in the organization, or is a received
   *     fax not fully received yet
   * @throws UBIKException for any other refusal or a network error
   */
  public FaxResponse get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(ApiRequest.of("GET", faxPath(id), readScope(orgId)).query("org_id", orgId))
        .check()
        .parse(FaxResponse.class);
  }

  /**
   * A link to the fax's PDF, valid 5 minutes: ask for a new one each time.
   *
   * @throws io.ubik.NotFoundException when the fax isn't in the organization, or is a received
   *     fax not fully received yet
   * @throws UBIKException with status 409 when the PDF of a sent fax was deleted; for any other
   *     refusal or a network error
   */
  public GetFaxDownloadResponse getPdfLink(String id) {
    String orgId = transport.getOrgId();
    // The link names no one: no login scope.
    ApiResponse response =
        transport.send(
            ApiRequest.of("GET", faxPath(id) + "/dl", "fax:" + orgId + ":r").query("org_id", orgId));
    GetFaxDownloadResponse link = response.check().parse(GetFaxDownloadResponse.class);
    if (link.getDownloadUrl() == null || link.getDownloadUrl().isEmpty()) {
      throw new UBIKException(
          "The response has no download_url", response.getStatusCode(), response.getRequestId(), null);
    }
    return link;
  }

  /**
   * Saves the fax's PDF to a file, replacing it when it exists, from a new link. The link is asked
   * for first: when it is refused, an existing file is left as it was. When the download itself
   * fails, the file is deleted.
   *
   * @throws io.ubik.NotFoundException when the fax isn't in the organization, or is a received
   *     fax not fully received yet
   * @throws UBIKException with status 409 when the PDF of a sent fax was deleted; for any other
   *     refusal or a network error
   * @throws IOException when the file can't be created or closed
   */
  public void downloadPdf(String id, Path path) throws IOException {
    Objects.requireNonNull(path, "path");
    GetFaxDownloadResponse link = getPdfLink(id);
    try (OutputStream out = Files.newOutputStream(path)) {
      transport.download(link.getDownloadUrl(), out);
    } catch (RuntimeException e) { // a UBIKException, or a link the client can't use
      Files.deleteIfExists(path);
      throw e;
    }
  }

  /**
   * Writes the fax's PDF to a stream, from a new link. The stream is left open.
   *
   * @throws io.ubik.NotFoundException when the fax isn't in the organization, or is a received
   *     fax not fully received yet
   * @throws UBIKException with status 409 when the PDF of a sent fax was deleted; for any other
   *     refusal or a network error
   */
  public void downloadPdf(String id, OutputStream out) {
    Objects.requireNonNull(out, "out");
    transport.download(getPdfLink(id).getDownloadUrl(), out);
  }

  private static String faxPath(String id) {
    return "/api/v1/fax/" + ApiRequest.segment(id, "id");
  }

  private Page<FaxResponse> listPage(Direction direction, ListFaxRequest request, int page) {
    String orgId = transport.getOrgId();
    ListFaxResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/fax/list", readScope(orgId))
                    .json(request.toJson(orgId, direction, page)))
            .check()
            .parse(ListFaxResponse.class);
    return new PageImpl<>(
        body.getData(), body.getTotal(), page, request.getNbPerPage(), next -> listPage(direction, request, next));
  }
}
