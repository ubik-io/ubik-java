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

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which account entries to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListEntriesRequest request = ListEntriesRequest.newBuilder()
 *     .setKind(Operator.EQUAL, CustomerKind.INVOICE)
 *     .setOccurredTimestampMilli(Operator.GREATER_OR_EQUAL, 1793505600000L)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and an entry is listed when it meets every one. With
 * {@link Operator#NOT_EQUAL}, an entry must differ from every value of the call; with any other
 * operator, it must meet the condition with at least one of them. To see the account as it stood
 * at a moment, keep the entries recorded up to it: {@code setCreatedTimestampMilli(
 * Operator.LESS_OR_EQUAL, moment)}.
 */
public final class ListEntriesRequest {

  /** The most entries per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The entries per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final EntrySortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListEntriesRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every entry, the latest first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the entries are sorted by. */
  public EntrySortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Entries per page. */
  public int getNbPerPage() {
    return nbPerPage;
  }

  /** The page the list starts at, from 1. */
  public int getPage() {
    return page;
  }

  /** The request body for one page. Internal: not part of this library's API. */
  public String toJson(String orgId, Language language, int page) {
    ListQuery query = new ListQuery();
    for (Condition condition : conditions) {
      query.add(condition.fieldName, condition.operator, condition.values);
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("language", language.getValue());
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

  /** Builds a {@link ListEntriesRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private EntrySortField sortField = EntrySortField.OCCURRED_TIMESTAMP_MILLI;
    private boolean isAscending = false;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the entries whose id compares to these values, as text. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      return addText("id", operator, id, moreIds, "id");
    }

    /**
     * Keeps the entries whose kind compares to these values, as text.
     *
     * @throws IllegalArgumentException for UNRECOGNIZED
     */
    public Builder setKind(Operator operator, CustomerKind kind, CustomerKind... moreKinds) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(kind, "kind");
      Objects.requireNonNull(moreKinds, "kind");
      List<String> values = new ArrayList<>();
      values.add(kindValue(kind));
      for (CustomerKind value : moreKinds) {
        values.add(kindValue(Objects.requireNonNull(value, "kind")));
      }
      conditions.add(new Condition("kind", operator, values));
      return this;
    }

    /** Keeps the entries whose invoice id compares to these values, as text. */
    public Builder setInvoiceId(Operator operator, String invoiceId, String... moreInvoiceIds) {
      return addText("invoice_id", operator, invoiceId, moreInvoiceIds, "invoiceId");
    }

    /** Keeps the entries that happened at a time that compares to these, in Unix milliseconds. */
    public Builder setOccurredTimestampMilli(
        Operator operator, long occurredTimestampMilli, long... moreOccurredTimestampMilli) {
      return addLong(
          "occurred_timestamp_milli", operator, occurredTimestampMilli, moreOccurredTimestampMilli,
          "moreOccurredTimestampMilli");
    }

    /** Keeps the entries recorded on the account at a time that compares to these, in Unix milliseconds. */
    public Builder setCreatedTimestampMilli(
        Operator operator, long createdTimestampMilli, long... moreCreatedTimestampMilli) {
      return addLong(
          "created_timestamp_milli", operator, createdTimestampMilli, moreCreatedTimestampMilli,
          "moreCreatedTimestampMilli");
    }

    /** Keeps the entries whose amount, in cents, compares to these. */
    public Builder setAmountCents(Operator operator, long amountCents, long... moreAmountCents) {
      return addLong("amount_cents", operator, amountCents, moreAmountCents, "moreAmountCents");
    }

    /** The order: by this field, ascending when isAscending is true. The latest first (when it happened, descending) by default. */
    public Builder setSort(EntrySortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Entries per page, from 1 to {@value ListEntriesRequest#MAX_NB_PER_PAGE}; {@value ListEntriesRequest#DEFAULT_NB_PER_PAGE} by default. */
    public Builder setNbPerPage(int nbPerPage) {
      if (nbPerPage < 1 || nbPerPage > MAX_NB_PER_PAGE) {
        throw new IllegalArgumentException("nbPerPage must be between 1 and " + MAX_NB_PER_PAGE);
      }
      this.nbPerPage = nbPerPage;
      return this;
    }

    /** The page to start at, from 1 (the default). The API refuses a page over 1,000,000 with a 400. */
    public Builder setPage(int page) {
      if (page < 1) {
        throw new IllegalArgumentException("page must be at least 1");
      }
      this.page = page;
      return this;
    }

    /** Builds the request. */
    public ListEntriesRequest build() {
      return new ListEntriesRequest(this);
    }

    private static String kindValue(CustomerKind kind) {
      if (kind == CustomerKind.UNRECOGNIZED) {
        throw new IllegalArgumentException("kind can't be UNRECOGNIZED");
      }
      return kind.getValue();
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
