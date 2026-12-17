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

package io.ubik.cdr;

import com.google.gson.annotations.SerializedName;
import io.ubik.Page;
import io.ubik.UBIKException;
import io.ubik.internal.ApiRequest;
import io.ubik.internal.PageImpl;
import io.ubik.internal.Transport;
import java.util.List;
import java.util.Objects;

/**
 * The CDRs of your organization: one record per call. Get it with
 * {@code client.cdrs()}.
 *
 * <p>The API key needs the right "Call history: Read".
 */
public final class Cdrs {

  private final Transport transport;

  /** Internal: get this service with {@code client.cdrs()}. */
  public Cdrs(Transport transport) {
    this.transport = transport;
  }

  /** The scope every CDR request needs. */
  static String scope(String orgId) {
    return "login:" + orgId + ":rw cdr:" + orgId + ":r";
  }

  /**
   * One CDR, with the call's steps, the resources it involved and its
   * recordings.
   *
   * @param id the CDR's id, for example from a cdr-add webhook
   * @throws io.ubik.NotFoundException when the CDR doesn't exist in this organization
   * @throws UBIKException for any other refusal or a network error. A key without "Call history:
   *     Read" gets no access token: the status is 400 and the message has invalid_scope
   */
  public CdrDetail get(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("GET", "/api/v1/cdr/" + ApiRequest.segment(id, "id"), scope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(CdrDetail.class);
  }

  /**
   * The first page of the CDRs the request selects, newest first unless the
   * request says otherwise. Use {@link Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal (400 names the cause) or a network error. A key without
   *     "Call history: Read" gets no access token: the status is 400 and the message has
   *     invalid_scope
   */
  public Page<CdrItem> list(ListCdrsRequest request) {
    Objects.requireNonNull(request, "request");
    return listPage(request, request.getPage());
  }

  /**
   * The first page of the CDRs of the last 31 days, newest first. Use {@link
   * Page#iterateAll()} for every page.
   *
   * @throws UBIKException for any refusal or a network error. A key without "Call history:
   *     Read" gets no access token: the status is 400 and the message has invalid_scope
   */
  public Page<CdrItem> list() {
    return list(ListCdrsRequest.newBuilder().build());
  }

  private Page<CdrItem> listPage(ListCdrsRequest request, int page) {
    String orgId = transport.getOrgId();
    ListCdrsResponse body =
        transport
            .send(
                ApiRequest.of("POST", "/api/v1/cdr/list", scope(orgId))
                    .json(request.toJson(orgId, page)))
            .check()
            .parse(ListCdrsResponse.class);
    return new PageImpl<>(
        body.data, body.total, page, request.getNbPerPage(), next -> listPage(request, next));
  }

  private static final class ListCdrsResponse {
    @SerializedName("data")
    private List<CdrItem> data;

    @SerializedName("total")
    private long total;
  }
}
