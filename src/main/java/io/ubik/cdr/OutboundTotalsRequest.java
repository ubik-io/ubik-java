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

import com.google.gson.JsonObject;
import io.ubik.internal.ListQuery;
import java.util.Collections;
import java.util.Objects;

/**
 * Which outgoing calls {@link Cdrs#getOutboundTotals} adds up: a period, and optionally one user or
 * phone.
 *
 * <pre>{@code
 * OutboundTotalsRequest request =
 *     OutboundTotalsRequest.newBuilder(periodStartMilli, periodEndMilli)
 *     .setResourceType(OutboundTotalsResourceType.USER)
 *     .setResourceId(userId)
 *     .build();
 * }</pre>
 *
 * <p>The period is at most 366 days; the API refuses a longer one with a 400.
 */
public final class OutboundTotalsRequest {

  private final long periodStartMilli;
  private final long periodEndMilli;
  private final OutboundTotalsResourceType resourceType;
  private final String resourceId;

  private OutboundTotalsRequest(Builder builder) {
    this.periodStartMilli = builder.periodStartMilli;
    this.periodEndMilli = builder.periodEndMilli;
    this.resourceType = builder.resourceType;
    this.resourceId = builder.resourceId;
  }

  /**
   * Starts a new request for the calls that started in a period: every call of the organization
   * until setResourceType and setResourceId name one resource.
   *
   * @param periodStartMilli the period's start, in Unix milliseconds (start_timestamp_milli &gt;=)
   * @param periodEndMilli the period's end, in Unix milliseconds, excluded (start_timestamp_milli
   *     &lt;)
   */
  public static Builder newBuilder(long periodStartMilli, long periodEndMilli) {
    return new Builder(periodStartMilli, periodEndMilli);
  }

  /** The period's start, in Unix milliseconds. */
  public long getPeriodStartMilli() {
    return periodStartMilli;
  }

  /** The period's end, in Unix milliseconds, excluded. */
  public long getPeriodEndMilli() {
    return periodEndMilli;
  }

  /** The resource type, or null for every call of the organization. */
  public OutboundTotalsResourceType getResourceType() {
    return resourceType;
  }

  /** The resource's id, or null. */
  public String getResourceId() {
    return resourceId;
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    ListQuery query = new ListQuery();
    query.add(
        "start_timestamp_milli",
        Operator.GREATER_OR_EQUAL,
        Collections.singletonList(Long.toString(periodStartMilli)));
    query.add(
        "start_timestamp_milli",
        Operator.LESS,
        Collections.singletonList(Long.toString(periodEndMilli)));
    if (resourceId != null) {
      query.add("resource_id", Operator.EQUAL, Collections.singletonList(resourceId));
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    if (resourceType != null) {
      body.addProperty("resource_type", resourceType.getValue());
    }
    body.add("list_query", query.toJson());
    return body.toString();
  }

  /** Builds a {@link OutboundTotalsRequest}. */
  public static final class Builder {
    private final long periodStartMilli;
    private final long periodEndMilli;
    private OutboundTotalsResourceType resourceType;
    private String resourceId;

    private Builder(long periodStartMilli, long periodEndMilli) {
      this.periodStartMilli = periodStartMilli;
      this.periodEndMilli = periodEndMilli;
    }

    /**
     * Only the calls of one resource of this type: USER or PHONE. Needs
     * setResourceId.
     */
    public Builder setResourceType(OutboundTotalsResourceType resourceType) {
      this.resourceType = Objects.requireNonNull(resourceType, "resourceType");
      return this;
    }

    /**
     * The id of the resource of the type set. Needs setResourceType.
     *
     * @throws IllegalArgumentException when it is empty: the API reads an empty id as no id
     */
    public Builder setResourceId(String resourceId) {
      Objects.requireNonNull(resourceId, "resourceId");
      if (resourceId.isEmpty()) {
        throw new IllegalArgumentException("resourceId can't be empty");
      }
      this.resourceId = resourceId;
      return this;
    }

    /**
     * Builds the request.
     *
     * @throws IllegalStateException when a resource type is set without a resource id, or the
     *     reverse: the API refuses both
     */
    public OutboundTotalsRequest build() {
      if (resourceType != null && resourceId == null) {
        throw new IllegalStateException("setResourceType needs setResourceId");
      }
      if (resourceId != null && resourceType == null) {
        throw new IllegalStateException("setResourceId needs setResourceType");
      }
      return new OutboundTotalsRequest(this);
    }
  }
}
