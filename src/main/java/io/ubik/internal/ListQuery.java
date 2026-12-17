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

package io.ubik.internal;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import java.util.List;

/** The API's list_query, which every list takes. Internal: not part of this library's API. */
public final class ListQuery {

  private final JsonArray operationList = new JsonArray();

  /** Adds a condition: an item must match all of them. */
  public ListQuery add(String fieldName, Operator operator, List<String> values) {
    JsonObject operation = new JsonObject();
    operation.addProperty("field_name", fieldName);
    operation.addProperty("operator", operator.getValue());
    JsonArray array = new JsonArray();
    values.forEach(array::add);
    operation.add("values", array);
    operationList.add(operation);
    return this;
  }

  /**
   * The query with its filter only, for a call that takes a list query but neither sorts nor
   * pages (the API accepts its sort and limit, and they change nothing).
   */
  public JsonObject toJson() {
    JsonObject filter = new JsonObject();
    filter.add("operation_list", operationList);
    JsonObject listQuery = new JsonObject();
    listQuery.add("filter", filter);
    return listQuery;
  }

  /** The whole query: every list sends its filter, its order and its page. */
  public JsonObject toJson(String sortFieldName, boolean isAscending, int nbPerPage, int page) {
    JsonObject filter = new JsonObject();
    filter.add("operation_list", operationList);
    JsonObject sort = new JsonObject();
    sort.addProperty("field_name", sortFieldName);
    sort.addProperty("is_ascending", isAscending);
    JsonObject limit = new JsonObject();
    limit.addProperty("nb_per_page", nbPerPage);
    limit.addProperty("page", page);
    JsonObject listQuery = new JsonObject();
    listQuery.add("filter", filter);
    listQuery.add("sort", sort);
    listQuery.add("limit", limit);
    return listQuery;
  }
}
