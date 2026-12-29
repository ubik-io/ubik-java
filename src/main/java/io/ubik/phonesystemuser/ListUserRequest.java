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
package io.ubik.phonesystemuser;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which phone system users to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListUserRequest request = ListUserRequest.newBuilder()
 *     .setBillingIdentityId(Operator.EQUAL, billingIdentityId)
 *     .setSort(UserSortField.CREATION_TIMESTAMP_MILLI, false)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and a user is listed
 * when it meets every one. The values of one call are alternatives: a user
 * meets the condition when it meets it for any one of them, whatever
 * the operator. So {@link Operator#NOT_EQUAL} with several values matches
 * every user.
 */
public final class ListUserRequest {

  /** The most users per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The users per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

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

  /** Starts a new request: every user, by name ascending. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the users are sorted by. */
  public UserSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Users per page. */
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
    private UserSortField sortField = UserSortField.FULLNAME;
    private boolean isAscending = true;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the users whose id compares to one of these values. With NOT_EQUAL, several values match every user. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      return addText("id", operator, id, moreIds, "id");
    }

    /** Keeps the users whose name compares to one of these values. With NOT_EQUAL, several values match every user. */
    public Builder setFullname(Operator operator, String fullname, String... moreFullnames) {
      return addText("fullname", operator, fullname, moreFullnames, "fullname");
    }

    /** Keeps the users whose login account's email compares to one of these values. An empty value finds the users without one. With NOT_EQUAL, several values match every user. */
    public Builder setAuthUserEmail(Operator operator, String authUserEmail, String... moreAuthUserEmails) {
      return addText("auth_user_email", operator, authUserEmail, moreAuthUserEmails, "authUserEmail");
    }

    /** Keeps the users whose billing identity's id compares to one of these values. An empty value finds the users without one. With NOT_EQUAL, several values match every user. */
    public Builder setBillingIdentityId(
        Operator operator, String billingIdentityId, String... moreBillingIdentityIds) {
      return addText(
          "billing_identity_id", operator, billingIdentityId, moreBillingIdentityIds, "billingIdentityId");
    }

    /** Keeps the users added at a time that compares to one of these, in Unix milliseconds. With NOT_EQUAL, several values match every user. */
    public Builder setCreationTimestampMilli(
        Operator operator, long creationTimestampMilli, long... moreCreationTimestampMilli) {
      return addLong(
          "creation_timestamp_milli", operator, creationTimestampMilli, moreCreationTimestampMilli,
          "moreCreationTimestampMilli");
    }

    /** The order: by this field, ascending when isAscending is true. By name ascending by default. */
    public Builder setSort(UserSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Users per page, from 1 to {@value ListUserRequest#MAX_NB_PER_PAGE}; {@value ListUserRequest#DEFAULT_NB_PER_PAGE} by default. */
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

    private Builder addLong(String fieldName, Operator operator, long first, long[] more, String name) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(more, name);
      List<String> values = new ArrayList<>();
      values.add(Long.toString(first));
      for (long value : more) {
        values.add(Long.toString(value));
      }
      conditions.add(new Condition(fieldName, operator, values));
      return this;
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
