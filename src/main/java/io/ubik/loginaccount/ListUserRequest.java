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
package io.ubik.loginaccount;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which login accounts to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListUserRequest request = ListUserRequest.newBuilder()
 *     .setFullname(Operator.GREATER_OR_EQUAL, "M")
 *     .setLastActivityTimestampMilli(Operator.GREATER, since)
 *     .setSort(UserSortField.LAST_ACTIVITY_TIMESTAMP_MILLI, false)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and one is listed when it meets
 * every one. The values of one call are alternatives: a login account meets the
 * condition when they meet it for any one of them, whatever the operator. So
 * {@link Operator#NOT_EQUAL} with several values matches every one.
 */
public final class ListUserRequest {

  /** The most login accounts per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final UserSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListUserRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every login account, by email ascending. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the login accounts are sorted by. */
  public UserSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Login accounts per page. */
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
    for (Condition condition : conditions) {
      query.add(condition.fieldName, condition.operator, condition.values);
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.add("list_query", query.toJson(sortField.getValue(), isAscending, nbPerPage, page));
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

  /** Builds a {@link ListUserRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private UserSortField sortField = UserSortField.EMAIL;
    private boolean isAscending = true;
    private int nbPerPage = MAX_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /**
     * Keeps the login accounts whose email compares to one of these values. The API
     * compares emails exactly and keeps them in lowercase: give the values in
     * lowercase. With NOT_EQUAL, several values match every one.
     */
    public Builder setEmail(Operator operator, String email, String... moreEmails) {
      return addText("email", operator, email, moreEmails, "email");
    }

    /**
     * Keeps the login accounts whose name compares to one of these values. With
     * NOT_EQUAL, several values match every one.
     */
    public Builder setFullname(Operator operator, String fullname, String... moreFullnames) {
      return addText("fullname", operator, fullname, moreFullnames, "fullname");
    }

    /**
     * Keeps the login accounts whose last sign-in or session refresh compares to one of
     * these times, in Unix milliseconds (0 for one that never signed in).
     * With NOT_EQUAL, several values match every one.
     */
    public Builder setLastActivityTimestampMilli(
        Operator operator, long lastActivityTimestampMilli, long... moreLastActivityTimestampMilli) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(moreLastActivityTimestampMilli, "moreLastActivityTimestampMilli");
      List<String> values = new ArrayList<>();
      values.add(Long.toString(lastActivityTimestampMilli));
      for (long value : moreLastActivityTimestampMilli) {
        values.add(Long.toString(value));
      }
      conditions.add(new Condition("last_activity_timestamp_milli", operator, values));
      return this;
    }

    /** The order: by this field, ascending when isAscending is true. By email ascending by default. */
    public Builder setSort(UserSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Login accounts per page, from 1 to {@value ListUserRequest#MAX_NB_PER_PAGE} (the default). */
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
    public ListUserRequest build() {
      return new ListUserRequest(this);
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
