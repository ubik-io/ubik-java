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
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Which CDRs to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListCdrsRequest request = ListCdrsRequest.newBuilder()
 *     .setStartTimestampMilli(Operator.GREATER_OR_EQUAL, from)
 *     .setStartTimestampMilli(Operator.LESS, to)
 *     .addDirection(Direction.INBOUND_PSTN)
 *     .build();
 * }</pre>
 *
 * <p>Without a lower bound on start_timestamp_milli, the API lists the 31 days
 * before the upper bound, or before now when there is none. The period may
 * span at most 93 days.
 *
 * <p>With a call conversation id ({@link Builder#addCallConversationId}), the
 * period has no default and no limit; a period, resource or direction you set
 * still applies. A conversation may give more than one CDR.
 */
public final class ListCdrsRequest {

  /** The most CDRs per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  private final ResourceType resourceType;
  private final String resourceId;
  private final List<Operator> startTimestampMilliOperators;
  private final List<Long> startTimestampMilliValues;
  private final List<Direction> directions;
  private final List<String> callConversationIds;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListCdrsRequest(Builder builder) {
    this.resourceType = builder.resourceType;
    this.resourceId = builder.resourceId;
    this.startTimestampMilliOperators = new ArrayList<>(builder.startTimestampMilliOperators);
    this.startTimestampMilliValues = new ArrayList<>(builder.startTimestampMilliValues);
    this.directions = new ArrayList<>(builder.directions);
    this.callConversationIds = new ArrayList<>(builder.callConversationIds);
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every CDR of the default period, newest first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The resource type, or null for every CDR. */
  public ResourceType getResourceType() {
    return resourceType;
  }

  /** The resource's id, or null. */
  public String getResourceId() {
    return resourceId;
  }

  /** The call directions kept; empty for all. */
  public List<Direction> getDirections() {
    return Collections.unmodifiableList(directions);
  }

  /** The call conversation ids kept; empty for all. */
  public List<String> getCallConversationIds() {
    return Collections.unmodifiableList(callConversationIds);
  }

  /** Oldest first when true; newest first otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** CDRs per page. */
  public int getNbPerPage() {
    return nbPerPage;
  }

  /** The page the list starts at, from 1. */
  public int getPage() {
    return page;
  }

  /** The request body for one page. Internal: not part of this library's API. */
  public String toJson(String orgId, int page) {
    ListQuery query = new ListQuery();
    if (resourceId != null) {
      query.add("resource_id", Operator.EQUAL, Collections.singletonList(resourceId));
    }
    for (int i = 0; i < startTimestampMilliOperators.size(); i++) {
      query.add(
          "start_timestamp_milli",
          startTimestampMilliOperators.get(i),
          Collections.singletonList(Long.toString(startTimestampMilliValues.get(i))));
    }
    if (!directions.isEmpty()) {
      List<String> values = new ArrayList<>();
      for (Direction direction : directions) {
        values.add(direction.getValue());
      }
      query.add("direction", Operator.EQUAL, values);
    }
    if (!callConversationIds.isEmpty()) {
      query.add("call_conversation_id", Operator.EQUAL, callConversationIds);
    }

    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    if (resourceType != null) {
      body.addProperty("resource_type", resourceType.getValue());
    }
    body.add("list_query", query.toJson("start_timestamp_milli", isAscending, nbPerPage, page));
    return body.toString();
  }

  /** Builds a {@link ListCdrsRequest}. */
  public static final class Builder {
    private ResourceType resourceType;
    private String resourceId;
    private final List<Operator> startTimestampMilliOperators = new ArrayList<>();
    private final List<Long> startTimestampMilliValues = new ArrayList<>();
    private final Set<Direction> directions = new LinkedHashSet<>();
    private final Set<String> callConversationIds = new LinkedHashSet<>();
    private boolean isAscending;
    private int nbPerPage = MAX_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Only the CDRs that touched a resource of this type. */
    public Builder setResourceType(ResourceType resourceType) {
      Objects.requireNonNull(resourceType, "resourceType");
      if (resourceType == ResourceType.UNRECOGNIZED) {
        throw new IllegalArgumentException("resourceType can't be UNRECOGNIZED");
      }
      this.resourceType = resourceType;
      return this;
    }

    /** Only the CDRs of this resource, of the resource type set; for NUMBER, the number. */
    public Builder setResourceId(String resourceId) {
      this.resourceId = Objects.requireNonNull(resourceId, "resourceId");
      return this;
    }

    /**
     * Keeps the calls whose start compares to this time, in Unix
     * milliseconds. Call it twice for a period.
     */
    public Builder setStartTimestampMilli(Operator operator, long startTimestampMilli) {
      startTimestampMilliOperators.add(Objects.requireNonNull(operator, "operator"));
      startTimestampMilliValues.add(startTimestampMilli);
      return this;
    }

    /** Keeps the calls of this direction; call it again to keep several. */
    public Builder addDirection(Direction direction) {
      Objects.requireNonNull(direction, "direction");
      if (direction == Direction.UNRECOGNIZED) {
        throw new IllegalArgumentException("direction can't be UNRECOGNIZED");
      }
      directions.add(direction);
      return this;
    }

    /**
     * Keeps the calls of this conversation, such as a {@link CdrItem#getCallConversationId()};
     * call it again to keep several. With it, the period has no default and no limit.
     *
     * @throws NullPointerException when the id is null
     * @throws IllegalArgumentException when the id is empty
     */
    public Builder addCallConversationId(String callConversationId) {
      Objects.requireNonNull(callConversationId, "callConversationId");
      if (callConversationId.isEmpty()) {
        throw new IllegalArgumentException("callConversationId can't be empty");
      }
      callConversationIds.add(callConversationId);
      return this;
    }

    /** Oldest first when true; newest first otherwise (the default). */
    public Builder setIsAscending(boolean isAscending) {
      this.isAscending = isAscending;
      return this;
    }

    /** CDRs per page, from 1 to {@value ListCdrsRequest#MAX_NB_PER_PAGE} (the default). */
    public Builder setNbPerPage(int nbPerPage) {
      if (nbPerPage < 1 || nbPerPage > MAX_NB_PER_PAGE) {
        throw new IllegalArgumentException("nbPerPage must be between 1 and " + MAX_NB_PER_PAGE);
      }
      this.nbPerPage = nbPerPage;
      return this;
    }

    /** The page to start at, from 1 (the default). */
    public Builder setPage(int page) {
      if (page < 1) {
        throw new IllegalArgumentException("page must be at least 1");
      }
      this.page = page;
      return this;
    }

    /**
     * Builds the request.
     *
     * @throws IllegalStateException when a resource id is set without a resource type
     */
    public ListCdrsRequest build() {
      if (resourceId != null && resourceType == null) {
        throw new IllegalStateException("setResourceId needs setResourceType");
      }
      return new ListCdrsRequest(this);
    }
  }
}
