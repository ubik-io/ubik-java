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
package io.ubik.contact;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which contacts to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListContactRequest request = ListContactRequest.newBuilder()
 *     .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, 1765000000000L)
 *     .setSort(ContactSortField.CREATION_TIMESTAMP_MILLI, false)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and a contact is listed
 * when it meets every one. The values of one call are alternatives: a contact
 * meets the condition when it meets it for any one of them, whatever
 * the operator. So {@link Operator#NOT_EQUAL} with several values matches
 * every contact.
 */
public final class ListContactRequest {

  /** The most contacts per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The contacts per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final ContactSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListContactRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every contact, by creation time ascending. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the contacts are sorted by. */
  public ContactSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Contacts per page. */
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

  /** Builds a {@link ListContactRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private ContactSortField sortField = ContactSortField.CREATION_TIMESTAMP_MILLI;
    private boolean isAscending = true;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the contacts whose id compares to one of these values. With NOT_EQUAL, several values match every contact. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      return addText("id", operator, id, moreIds, "id");
    }

    /** Keeps the contacts whose full name compares to one of these values. With NOT_EQUAL, several values match every contact. */
    public Builder setFullname(Operator operator, String fullname, String... moreFullnames) {
      return addText("fullname", operator, fullname, moreFullnames, "fullname");
    }

    /** Keeps the contacts whose company compares to one of these values. With NOT_EQUAL, several values match every contact. */
    public Builder setCompanyName(Operator operator, String companyName, String... moreCompanyNames) {
      return addText("company_name", operator, companyName, moreCompanyNames, "companyName");
    }

    /** Keeps the contacts added at a time that compares to one of these, in Unix milliseconds. With NOT_EQUAL, several values match every contact. */
    public Builder setCreationTimestampMilli(
        Operator operator, long creationTimestampMilli, long... moreCreationTimestampMilli) {
      return addLong(
          "creation_timestamp_milli", operator, creationTimestampMilli, moreCreationTimestampMilli,
          "moreCreationTimestampMilli");
    }

    /** The order: by this field, ascending when isAscending is true. By creation time ascending (the oldest first) by default. */
    public Builder setSort(ContactSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Contacts per page, from 1 to {@value ListContactRequest#MAX_NB_PER_PAGE}; {@value ListContactRequest#DEFAULT_NB_PER_PAGE} by default. */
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
    public ListContactRequest build() {
      return new ListContactRequest(this);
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
