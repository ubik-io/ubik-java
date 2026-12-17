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

  /**
   * The audio quality of a CDR: a summary of each leg of your organization's
   * phones, kept 15 days. A call older than that comes back with state
   * EXPIRED, and one without quality data with NONE: both are answers, not
   * errors. Each leg's page count says how many pages {@link #getQualityPage}
   * has.
   *
   * @param id the CDR's id
   * @throws io.ubik.NotFoundException when the CDR doesn't exist in this organization
   * @throws UBIKException with status 502 when the quality data can't be read: try again later;
   *     for any other refusal or a network error
   */
  public Quality getQuality(String id) {
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of(
                    "GET", "/api/v1/cdr/" + ApiRequest.segment(id, "id") + "/quality", scope(orgId))
                .query("org_id", orgId))
        .check()
        .parse(Quality.class);
  }

  /**
   * The first page of a leg's quality graph, in slices of 250 ms (the API's
   * defaults).
   *
   * @param id the CDR's id
   * @param legId a {@link QualityLeg#getLegId()} from {@link #getQuality}
   * @throws io.ubik.NotFoundException when the CDR, the leg or the page doesn't exist, or the
   *     quality data has expired
   * @throws UBIKException with status 502 when the quality data can't be read: try again later;
   *     for any other refusal or a network error
   */
  public QualityPage getQualityPage(String id, String legId) {
    return qualityPage(id, legId, null, null);
  }

  /**
   * One page of a leg's quality graph, in slices of 250 ms (the API's
   * default).
   *
   * @param id the CDR's id
   * @param legId a {@link QualityLeg#getLegId()} from {@link #getQuality}
   * @param page the page, from 0 to the leg's page count - 1
   * @throws IllegalArgumentException when page is negative
   * @throws io.ubik.NotFoundException when the CDR, the leg or the page doesn't exist, or the
   *     quality data has expired
   * @throws UBIKException with status 502 when the quality data can't be read: try again later;
   *     for any other refusal or a network error
   */
  public QualityPage getQualityPage(String id, String legId, int page) {
    return qualityPage(id, legId, page, null);
  }

  /**
   * One page of a leg's quality graph, cut into slices of bucketMilli.
   *
   * @param id the CDR's id
   * @param legId a {@link QualityLeg#getLegId()} from {@link #getQuality}
   * @param page the page, from 0 to the leg's page count - 1
   * @param bucketMilli the size of a slice, in milliseconds, from 100 to 60000; sent as given: the
   *     API refuses 1 to 99 and over 60000 with a 400, and gives slices of 250 ms for 0
   * @throws IllegalArgumentException when page is negative
   * @throws io.ubik.NotFoundException when the CDR, the leg or the page doesn't exist, or the
   *     quality data has expired
   * @throws UBIKException with status 502 when the quality data can't be read: try again later;
   *     400 for a bucketMilli the API refuses; for any other refusal or a network error
   */
  public QualityPage getQualityPage(String id, String legId, int page, int bucketMilli) {
    return qualityPage(id, legId, page, bucketMilli);
  }

  private QualityPage qualityPage(String id, String legId, Integer page, Integer bucketMilli) {
    if (page != null && page < 0) {
      throw new IllegalArgumentException("page can't be negative");
    }
    String orgId = transport.getOrgId();
    ApiRequest request =
        ApiRequest.of(
                "GET",
                "/api/v1/cdr/"
                    + ApiRequest.segment(id, "id")
                    + "/quality/"
                    + ApiRequest.segment(legId, "legId"),
                scope(orgId))
            .query("org_id", orgId);
    if (page != null) {
      request.query("page", Integer.toString(page));
    }
    if (bucketMilli != null) {
      request.query("bucket_milli", Integer.toString(bucketMilli));
    }
    return transport.send(request).check().parse(QualityPage.class);
  }

  /**
   * The totals of the organization's incoming calls from outside numbers,
   * per half-hour (UTC), over a period of at most 366 days: how many calls,
   * how each one ended, how long callers waited for a person to answer, the
   * calls put on hold, and whether the missed calls were called back.
   * Internal calls are not counted. Add the half-hours up in your own time
   * zone.
   *
   * @throws UBIKException with status 400 when the request is refused, for example a period
   *     longer than 366 days; for any other refusal or a network error
   */
  public TotalsResponse getTotals(TotalsRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("POST", "/api/v1/cdr/totals", scope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(TotalsResponse.class);
  }

  /**
   * The totals of the organization's calls to outside numbers, per half-hour
   * (UTC), over a period of at most 366 days: how many calls, how many were
   * answered and how long the answered calls lasted; the same calls are also
   * added up per user and per phone that placed them, each described as it
   * is now. Calls to numbers of other organizations on UBIK are counted;
   * internal and emergency calls are not. Add the half-hours up in your own
   * time zone.
   *
   * @throws UBIKException with status 400 when the request is refused, for example a period
   *     longer than 366 days; for any other refusal or a network error
   */
  public OutboundTotalsResponse getOutboundTotals(OutboundTotalsRequest request) {
    Objects.requireNonNull(request, "request");
    String orgId = transport.getOrgId();
    return transport
        .send(
            ApiRequest.of("POST", "/api/v1/cdr/outbound/totals", scope(orgId))
                .json(request.toJson(orgId)))
        .check()
        .parse(OutboundTotalsResponse.class);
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
