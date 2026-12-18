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
 * Which receipts to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListReceiptRequest request = ListReceiptRequest.newBuilder()
 *     .setEntryId("entry-1", "entry-2")
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and a receipt is listed when it meets every one. A
 * condition keeps the receipts whose id is one of its ids.
 */
public final class ListReceiptRequest {

  /** The most receipts per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The receipts per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  /** The most ids one condition can hold. */
  public static final int MAX_IDS = 100;

  private final List<Condition> conditions;
  private final ReceiptSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListReceiptRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every receipt, by when it was made, oldest first. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the receipts are sorted by. */
  public ReceiptSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. No effect with {@link ReceiptSortField#UNSPECIFIED}. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Receipts per page. */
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
      query.add(condition.fieldName, Operator.EQUAL, condition.values);
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("language", language.getValue());
    body.add("list_query", query.toJson(sortField.getValue(), isAscending, nbPerPage, page));
    return body.toString();
  }

  private static final class Condition {
    private final String fieldName;
    private final List<String> values;

    private Condition(String fieldName, List<String> values) {
      this.fieldName = fieldName;
      this.values = values;
    }
  }

  /** Builds a {@link ListReceiptRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private ReceiptSortField sortField = ReceiptSortField.UNSPECIFIED;
    private boolean isAscending = false;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /**
     * Keeps the receipts of these payments ({@link ListedReceipt#getEntryId()}), 1 to
     * {@value ListReceiptRequest#MAX_IDS} ids.
     *
     * @throws IllegalArgumentException for more than {@value ListReceiptRequest#MAX_IDS} ids
     */
    public Builder setEntryId(String entryId, String... moreEntryIds) {
      return addIds("entry_id", entryId, moreEntryIds, "entryId");
    }

    /**
     * Keeps the receipts of these card charges ({@link ListedReceipt#getChargeId()}), 1 to
     * {@value ListReceiptRequest#MAX_IDS} ids.
     *
     * @throws IllegalArgumentException for more than {@value ListReceiptRequest#MAX_IDS} ids
     */
    public Builder setChargeId(String chargeId, String... moreChargeIds) {
      return addIds("charge_id", chargeId, moreChargeIds, "chargeId");
    }

    /**
     * The order: by this field, ascending when isAscending is true. By when the receipt was made,
     * oldest first, by default ({@link ReceiptSortField#UNSPECIFIED}, where isAscending has no
     * effect).
     */
    public Builder setSort(ReceiptSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Receipts per page, from 1 to {@value ListReceiptRequest#MAX_NB_PER_PAGE}; {@value ListReceiptRequest#DEFAULT_NB_PER_PAGE} by default. */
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
    public ListReceiptRequest build() {
      return new ListReceiptRequest(this);
    }

    private Builder addIds(String fieldName, String first, String[] more, String name) {
      Objects.requireNonNull(first, name);
      Objects.requireNonNull(more, name);
      if (more.length + 1 > MAX_IDS) {
        throw new IllegalArgumentException(name + " takes 1 to " + MAX_IDS + " ids");
      }
      List<String> values = new ArrayList<>();
      values.add(first);
      for (String value : more) {
        values.add(Objects.requireNonNull(value, name));
      }
      conditions.add(new Condition(fieldName, values));
      return this;
    }
  }
}
