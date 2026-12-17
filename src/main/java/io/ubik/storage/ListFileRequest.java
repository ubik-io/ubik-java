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
package io.ubik.storage;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which files to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListFileRequest request = ListFileRequest.newBuilder()
 *     .setId(Operator.EQUAL, "a-file-id", "another-file-id")
 *     .build();
 * }</pre>
 *
 * <p>Each setter call adds a condition, and a file is listed when it meets
 * every one. The values of one call are alternatives: a file meets the
 * condition when it meets it for any one of them, whatever the operator. So
 * {@link Operator#NOT_EQUAL} with several values matches every file.
 */
public final class ListFileRequest {

  /** The most files per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  /** The files per page when not set. */
  public static final int DEFAULT_NB_PER_PAGE = 100;

  private final List<List<String>> ids;
  private final List<Operator> operators;
  private final FileSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListFileRequest(Builder builder) {
    this.ids = new ArrayList<>(builder.ids);
    this.operators = new ArrayList<>(builder.operators);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every file, by id ascending. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the files are sorted by. */
  public FileSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Files per page. */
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
    for (int i = 0; i < ids.size(); i++) {
      query.add("id", operators.get(i), ids.get(i));
    }
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.add("list_query", query.toJson(sortField.getValue(), isAscending, nbPerPage, page));
    return body.toString();
  }

  /** Builds a {@link ListFileRequest}. */
  public static final class Builder {

    private final List<List<String>> ids = new ArrayList<>();
    private final List<Operator> operators = new ArrayList<>();
    private FileSortField sortField = FileSortField.ID;
    private boolean isAscending = true;
    private int nbPerPage = DEFAULT_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the files whose id compares to one of these values. With NOT_EQUAL, several values match every file. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      Objects.requireNonNull(operator, "operator");
      Objects.requireNonNull(id, "id");
      Objects.requireNonNull(moreIds, "id");
      List<String> values = new ArrayList<>();
      values.add(id);
      for (String more : moreIds) {
        values.add(Objects.requireNonNull(more, "id"));
      }
      operators.add(operator);
      ids.add(values);
      return this;
    }

    /** The order: by this field, ascending when isAscending is true. By id ascending by default. */
    public Builder setSort(FileSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Files per page, from 1 to {@value ListFileRequest#MAX_NB_PER_PAGE}; {@value ListFileRequest#DEFAULT_NB_PER_PAGE} by default. */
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
    public ListFileRequest build() {
      return new ListFileRequest(this);
    }
  }
}
