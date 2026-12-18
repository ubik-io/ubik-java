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
package io.ubik.invoice;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which invoices to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListInvoiceRequest request = ListInvoiceRequest.newBuilder()
 *     .setStatus(Operator.EQUAL, InvoiceStatus.DUE, InvoiceStatus.OVERDUE)
 *     .setIssuedTimestampMilli(Operator.GREATER_OR_EQUAL, 1793505600000L)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and an invoice is listed when it meets every one. With
 * {@link Operator#NOT_EQUAL}, an invoice must differ from every value of the call; with any other
 * operator, it must meet the condition with at least one of them. Text is compared as written,
 * capitals included.
 */
public final class ListInvoiceRequest {

  /** The most invoices per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The invoices per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final InvoiceSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListInvoiceRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every invoice, the latest issued first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the invoices are sorted by. */
  public InvoiceSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Invoices per page. */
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

  /** Builds a {@link ListInvoiceRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private InvoiceSortField sortField = InvoiceSortField.ISSUED_TIMESTAMP_MILLI;
    private boolean isAscending = false;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the invoices whose id compares to these values, as text. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      return addText("id", operator, id, moreIds, "id");
    }

    /**
     * Keeps the invoices whose payment status is one of these ({@link Operator#EQUAL}) or none of
     * them ({@link Operator#NOT_EQUAL}).
     *
     * @throws IllegalArgumentException for another operator, which the API refuses, or for
     *     UNRECOGNIZED
     */
    public Builder setStatus(Operator operator, InvoiceStatus status, InvoiceStatus... moreStatuses) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(status, "status");
      Objects.requireNonNull(moreStatuses, "status");
      if (operator != Operator.EQUAL && operator != Operator.NOT_EQUAL) {
        throw new IllegalArgumentException("status takes EQUAL or NOT_EQUAL only");
      }
      List<String> values = new ArrayList<>();
      values.add(statusValue(status));
      for (InvoiceStatus value : moreStatuses) {
        values.add(statusValue(Objects.requireNonNull(value, "status")));
      }
      conditions.add(new Condition("status", operator, values));
      return this;
    }

    /**
     * Keeps the invoices whose kind compares to these values, as text: MONTHLY for a billing
     * period's invoice, EQUIPMENT for an equipment order's.
     */
    public Builder setKind(Operator operator, String kind, String... moreKinds) {
      return addText("kind", operator, kind, moreKinds, "kind");
    }

    /** Keeps the invoices whose equipment order id compares to these values, as text (empty on a monthly invoice). */
    public Builder setOrderId(Operator operator, String orderId, String... moreOrderIds) {
      return addText("order_id", operator, orderId, moreOrderIds, "orderId");
    }

    /** Keeps the invoices whose number compares to these values, as text. */
    public Builder setInvoiceNumber(Operator operator, String invoiceNumber, String... moreInvoiceNumbers) {
      return addText("invoice_number", operator, invoiceNumber, moreInvoiceNumbers, "invoiceNumber");
    }

    /** Keeps the invoices whose currency compares to these three-letter codes (CAD), as text. */
    public Builder setCurrency(Operator operator, String currency, String... moreCurrencies) {
      return addText("currency", operator, currency, moreCurrencies, "currency");
    }

    /** Keeps the invoices whose rank among your organization's invoices, from 1, compares to these. */
    public Builder setOrgSequence(Operator operator, long orgSequence, long... moreOrgSequences) {
      return addLong("org_sequence", operator, orgSequence, moreOrgSequences, "moreOrgSequences");
    }

    /** Keeps the invoices whose billing period starts at a time that compares to these, in Unix milliseconds. */
    public Builder setPeriodStartTimestampMilli(
        Operator operator, long periodStartTimestampMilli, long... morePeriodStartTimestampMilli) {
      return addLong(
          "period_start_timestamp_milli", operator, periodStartTimestampMilli,
          morePeriodStartTimestampMilli, "morePeriodStartTimestampMilli");
    }

    /** Keeps the invoices whose billing period ends at a time that compares to these, in Unix milliseconds. */
    public Builder setPeriodEndTimestampMilli(
        Operator operator, long periodEndTimestampMilli, long... morePeriodEndTimestampMilli) {
      return addLong(
          "period_end_timestamp_milli", operator, periodEndTimestampMilli,
          morePeriodEndTimestampMilli, "morePeriodEndTimestampMilli");
    }

    /** Keeps the invoices issued at a time that compares to these, in Unix milliseconds. */
    public Builder setIssuedTimestampMilli(
        Operator operator, long issuedTimestampMilli, long... moreIssuedTimestampMilli) {
      return addLong(
          "issued_timestamp_milli", operator, issuedTimestampMilli, moreIssuedTimestampMilli,
          "moreIssuedTimestampMilli");
    }

    /** Keeps the invoices whose total, taxes included, in cents, compares to these. */
    public Builder setTotalCents(Operator operator, long totalCents, long... moreTotalCents) {
      return addLong("total_cents", operator, totalCents, moreTotalCents, "moreTotalCents");
    }

    /** Keeps the invoices recorded at a time that compares to these, in Unix milliseconds. */
    public Builder setCreatedTimestampMilli(
        Operator operator, long createdTimestampMilli, long... moreCreatedTimestampMilli) {
      return addLong(
          "created_timestamp_milli", operator, createdTimestampMilli, moreCreatedTimestampMilli,
          "moreCreatedTimestampMilli");
    }

    /** The order: by this field, ascending when isAscending is true. The latest issued first by default. */
    public Builder setSort(InvoiceSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Invoices per page, from 1 to {@value ListInvoiceRequest#MAX_NB_PER_PAGE}; {@value ListInvoiceRequest#DEFAULT_NB_PER_PAGE} by default. */
    public Builder setNbPerPage(int nbPerPage) {
      if (nbPerPage < 1 || nbPerPage > MAX_NB_PER_PAGE) {
        throw new IllegalArgumentException("nbPerPage must be between 1 and " + MAX_NB_PER_PAGE);
      }
      this.nbPerPage = nbPerPage;
      return this;
    }

    /** The page to start at, from 1 (the default). The API refuses a page over 100,000 with a 400. */
    public Builder setPage(int page) {
      if (page < 1) {
        throw new IllegalArgumentException("page must be at least 1");
      }
      this.page = page;
      return this;
    }

    /** Builds the request. */
    public ListInvoiceRequest build() {
      return new ListInvoiceRequest(this);
    }

    private static String statusValue(InvoiceStatus status) {
      if (status == InvoiceStatus.UNRECOGNIZED) {
        throw new IllegalArgumentException("status can't be UNRECOGNIZED");
      }
      return status.getValue();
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
