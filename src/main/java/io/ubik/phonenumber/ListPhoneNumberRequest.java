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
package io.ubik.phonenumber;

import com.google.gson.JsonObject;
import io.ubik.cdr.Operator;
import io.ubik.internal.ListQuery;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Which phone numbers to list, in which order, and how many per page.
 *
 * <pre>{@code
 * ListPhoneNumberRequest request = ListPhoneNumberRequest.newBuilder()
 *     .setStatus(Operator.EQUAL, PhoneNumberStatus.ACTIVE)
 *     .setSort(PhoneNumberSortField.DESCRIPTION, true)
 *     .build();
 * }</pre>
 *
 * <p>Numbers pending activation are listed too: filter on the status to leave
 * them out. Each setter call adds a condition, and a phone number is listed
 * when it meets every one. The values of one call are alternatives: a phone
 * number meets the condition when it meets it for any one of them, whatever
 * the operator. So {@link Operator#NOT_EQUAL} with several values matches
 * every phone number.
 */
public final class ListPhoneNumberRequest {

  /** The most phone numbers per page the API gives. */
  public static final int MAX_NB_PER_PAGE = 100;

  private final List<Condition> conditions;
  private final PhoneNumberSortField sortField;
  private final boolean isAscending;
  private final int nbPerPage;
  private final int page;

  private ListPhoneNumberRequest(Builder builder) {
    this.conditions = new ArrayList<>(builder.conditions);
    this.sortField = builder.sortField;
    this.isAscending = builder.isAscending;
    this.nbPerPage = builder.nbPerPage;
    this.page = builder.page;
  }

  /** Starts a new request: every phone number, by number ascending. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The field the phone numbers are sorted by. */
  public PhoneNumberSortField getSortField() {
    return sortField;
  }

  /** Ascending when true; descending otherwise. */
  public boolean getIsAscending() {
    return isAscending;
  }

  /** Phone numbers per page. */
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

  /** Builds a {@link ListPhoneNumberRequest}. */
  public static final class Builder {
    private final List<Condition> conditions = new ArrayList<>();
    private PhoneNumberSortField sortField = PhoneNumberSortField.PHONE_NUMBER_E164;
    private boolean isAscending = true;
    private int nbPerPage = MAX_NB_PER_PAGE;
    private int page = 1;

    private Builder() {}

    /** Keeps the phone numbers whose id compares to one of these values. With NOT_EQUAL, several values match every phone number. */
    public Builder setId(Operator operator, String id, String... moreIds) {
      return addText("id", operator, id, moreIds, "id");
    }

    /** Keeps the phone numbers whose number, in E.164 format (+15145550123), compares to one of these values. With NOT_EQUAL, several values match every phone number. */
    public Builder setPhoneNumberE164(Operator operator, String phoneNumberE164, String... morePhoneNumberE164) {
      return addText("phone_number_e164", operator, phoneNumberE164, morePhoneNumberE164, "phoneNumberE164");
    }

    /** Keeps the phone numbers whose description compares to one of these values. With NOT_EQUAL, several values match every phone number. */
    public Builder setDescription(Operator operator, String description, String... moreDescriptions) {
      return addText("description", operator, description, moreDescriptions, "description");
    }

    /** Keeps the phone numbers whose billing identity's id compares to one of these values: an empty value with EQUAL finds those without one. With NOT_EQUAL, several values match every phone number. */
    public Builder setBillingIdentityId(
        Operator operator, String billingIdentityId, String... moreBillingIdentityIds) {
      return addText(
          "billing_identity_id", operator, billingIdentityId, moreBillingIdentityIds, "billingIdentityId");
    }

    /** Keeps the phone numbers added at a time that compares to one of these, in Unix milliseconds. With NOT_EQUAL, several values match every phone number. */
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

    /** Keeps the phone numbers whose status compares to one of these. With NOT_EQUAL, several values match every phone number. */
    public Builder setStatus(Operator operator, PhoneNumberStatus status, PhoneNumberStatus... moreStatuses) {
      Objects.requireNonNull(moreStatuses, "status");
      List<String> values = new ArrayList<>();
      values.add(known(status));
      for (PhoneNumberStatus value : moreStatuses) {
        values.add(known(value));
      }
      conditions.add(new Condition("status", Objects.requireNonNull(operator, "operator"), values));
      return this;
    }

    /** Keeps the phone numbers whose type compares to one of these. With NOT_EQUAL, several values match every phone number. */
    public Builder setType(Operator operator, PhoneNumberType type, PhoneNumberType... moreTypes) {
      Objects.requireNonNull(moreTypes, "type");
      List<String> values = new ArrayList<>();
      values.add(known(type));
      for (PhoneNumberType value : moreTypes) {
        values.add(known(value));
      }
      conditions.add(new Condition("type", Objects.requireNonNull(operator, "operator"), values));
      return this;
    }

    /** The order: by this field, ascending when isAscending is true. By number ascending by default. */
    public Builder setSort(PhoneNumberSortField field, boolean isAscending) {
      this.sortField = Objects.requireNonNull(field, "field");
      this.isAscending = isAscending;
      return this;
    }

    /** Phone numbers per page, from 1 to {@value ListPhoneNumberRequest#MAX_NB_PER_PAGE} (the default). */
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
    public ListPhoneNumberRequest build() {
      return new ListPhoneNumberRequest(this);
    }

    private static String known(PhoneNumberStatus status) {
      Objects.requireNonNull(status, "status");
      if (status == PhoneNumberStatus.UNRECOGNIZED) {
        throw new IllegalArgumentException("status can't be UNRECOGNIZED");
      }
      return status.getValue();
    }

    private static String known(PhoneNumberType type) {
      Objects.requireNonNull(type, "type");
      if (type == PhoneNumberType.UNRECOGNIZED) {
        throw new IllegalArgumentException("type can't be UNRECOGNIZED");
      }
      return type.getValue();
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
