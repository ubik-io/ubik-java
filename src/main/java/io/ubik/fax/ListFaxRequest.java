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

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Which faxes to list, in which order, and how many per page. The direction (sent or received)
 * is given to {@link Faxes#list(Direction, ListFaxRequest)}.
 *
 * <pre>{@code
 * ListFaxRequest request = ListFaxRequest.newBuilder()
 *     .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, from)
 *     .setCreationTimestampMilli(Operator.LESS, to)
 *     .setStatus(Operator.EQUAL, Status.FAILED)
 *     .build();
 * }</pre>
 *
 * <p>Without a lower bound on the creation time, the API lists the 31 days before the upper
 * bound, or before now when there is none. The period may span at most 93 days: a longer one is
 * refused with status 400.
 *
 * <p>Each setter call adds a condition, and a fax is listed when it meets every one. The values
 * of one call are alternatives: a fax meets the condition when it meets it for any one of them,
 * whatever the operator. So {@link Operator#NOT_EQUAL} with several values matches every fax.
 */
public final class ListFaxRequest {

  /** The most faxes per page the API gives, and the default. */
  public static final int MAX_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListFaxRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: the last 31 days, newest first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** Oldest first when true; newest first otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Faxes per page. */
  public int getNbPerPage() {
    return nbPerPage;
  }

  /** The page the list starts at, from 1. */
  public int getPage() {
    return page;
  }

  /** The request body for one page. Internal: not part of this library's API. */
  public String toJson(String orgId, Direction direction, int page) {
    ListQuery query = new ListQuery();
    for (Condition condition : conditions) {
      query.add(condition.fieldName, condition.operator, condition.values);
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("direction", direction.getValue());
    body.add("list_query", query.toJson("creation_timestamp_milli", isAscending, nbPerPage, page));
    return body.toString();
  }

  private static final class Condition {
    private final String fieldName;
    private final Operator operator;
    private final List<String> values;

    private Condition(String fieldName, Operator operator, List<String> values) {
      this.fieldName = fieldName;
      this.operator = operator;
      this.values = values;
    }
  }

  /** Builds a {@link ListFaxRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private boolean isAscending;
    private int nbPerPage = MAX_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /**
     * Keeps the faxes sent or received at a time that compares to this one, in Unix
     * milliseconds. One value per call: call it twice for a period. NOT_EQUAL doesn't bound the
     * period, so the 31 days before now still apply.
     */
    public Builder setCreationTimestampMilli(Operator operator, long creationTimestampMilli) {
      Objects.requireNonNull(operator, "operator");
      conditions.add(
          new Condition(
              "creation_timestamp_milli",
              operator,
              Collections.singletonList(Long.toString(creationTimestampMilli))));
      return this;
    }

    /**
     * Keeps the faxes whose status compares to one of these. Ignored by the API on received
     * faxes: only fully received ones are listed.
     */
    public Builder setStatus(Operator operator, Status status, Status... moreStatuses) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(moreStatuses, "status");
      List<String> values = new ArrayList<>();
      values.add(statusValue(status));
      for (Status more : moreStatuses) {
        values.add(statusValue(more));
      }
      conditions.add(new Condition("status", operator, values));
      return this;
    }

    private static String statusValue(Status status) {
      Objects.requireNonNull(status, "status");
      if (status == Status.UNRECOGNIZED) {
        throw new IllegalArgumentException("status can't be UNRECOGNIZED");
      }
      return status.getValue();
    }

    /** Keeps the faxes of a fax number whose id compares to one of these values. */
    public Builder setPhoneNumberId(Operator operator, String phoneNumberId, String... morePhoneNumberIds) {
      return addText("phone_number_id", operator, phoneNumberId, morePhoneNumberIds, "phoneNumberId");
    }

    /** Keeps the faxes whose sending number (E.164) compares to one of these values. */
    public Builder setSrc(Operator operator, String src, String... moreSrcs) {
      return addText("src", operator, src, moreSrcs, "src");
    }

    /** Keeps the faxes whose destination number (E.164) compares to one of these values. */
    public Builder setDst(Operator operator, String dst, String... moreDsts) {
      return addText("dst", operator, dst, moreDsts, "dst");
    }

    /** Keeps the faxes whose sender's email compares to one of these values. */
    public Builder setSentByEmail(Operator operator, String sentByEmail, String... moreSentByEmails) {
      return addText("sent_by_email", operator, sentByEmail, moreSentByEmails, "sentByEmail");
    }

    /** Oldest first when true; newest first otherwise (the default). Faxes are always sorted by time. */
    public Builder setIsAscending(boolean isAscending) {
      this.isAscending = isAscending;
      return this;
    }

    /** Faxes per page, from 1 to {@value ListFaxRequest#MAX_NB_PER_PAGE} (the default). */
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

    /** Builds the request. */
    public ListFaxRequest build() {
      return new ListFaxRequest(this);
    }

    private Builder addText(
        String fieldName, Operator operator, String first, String[] more, String name) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(first, name);
      Objects.requireNonNull(more, name);
      List<String> values = new ArrayList<>();
      values.add(first);
      for (String value : more) {
        values.add(Objects.requireNonNull(value, name));
      }
      conditions.add(new Condition(fieldName, operator, values));
      return this;
    }
  }
}
