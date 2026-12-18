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
package io.ubik.payment;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which payment methods to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListPaymentMethodRequest request = ListPaymentMethodRequest.newBuilder()
 *     .setCreationTimestampMilli(Operator.GREATER_OR_EQUAL, 1790859600000L)
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and a payment method is listed when it meets every one.
 * With several values, a payment method meets a condition when it meets it for one of them, with
 * every operator: {@link Operator#NOT_EQUAL} with two different values therefore matches every
 * payment method.
 */
public final class ListPaymentMethodRequest {

  /** The most payment methods per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The payment methods per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final PaymentMethodSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListPaymentMethodRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every payment method, newest first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the payment methods are sorted by. */
  public PaymentMethodSortField getSortField() {
    return sortField;
  }

  /** Ascending (oldest first) when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Payment methods per page. */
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

  /** Builds a {@link ListPaymentMethodRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private PaymentMethodSortField sortField = PaymentMethodSortField.CREATION_TIMESTAMP_MILLI;
    private boolean isAscending = false;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the payment methods added at a time that compares to these, in Unix milliseconds. */
    public Builder setCreationTimestampMilli(
        Operator operator, long creationTimestampMilli, long... moreCreationTimestampMilli) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(moreCreationTimestampMilli, "moreCreationTimestampMilli");
      List<String> values = new ArrayList<>();
      values.add(Long.toString(creationTimestampMilli));
      for (long value : moreCreationTimestampMilli) {
        values.add(Long.toString(value));
      }
      conditions.add(new Condition("creation_timestamp_milli", operator, values));
      return this;
    }

    /** The order: by this field, ascending (oldest first) when isAscending is true. Newest first by default. */
    public Builder setSort(PaymentMethodSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Payment methods per page, from 1 to {@value ListPaymentMethodRequest#MAX_NB_PER_PAGE}; {@value ListPaymentMethodRequest#DEFAULT_NB_PER_PAGE} by default. */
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
    public ListPaymentMethodRequest build() {
      return new ListPaymentMethodRequest(this);
    }
  }
}
