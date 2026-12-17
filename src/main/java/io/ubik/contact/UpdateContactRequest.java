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
import java.util.List;
import java.util.Objects;

/**
 * The fields of a contact to change, for {@link Contacts#update}. Only the fields set are sent;
 * the others stay as they are.
 *
 * <p>The API checks the values as for an add, and answers 400 with the reason: an empty name, a
 * number list with no number, and so on.
 */
public final class UpdateContactRequest {

  private final JsonObject update;

  private UpdateContactRequest(JsonObject update) {
    this.update = update;
  }

  /** Starts a new update: nothing set. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.add("update", update);
    return body.toString();
  }

  /** Builds an {@link UpdateContactRequest}. */
  public static final class Builder {
    private final JsonObject update = new JsonObject();

    private Builder() {}

    /** The new full name, 1 to 320 characters. */
    public Builder setFullname(String fullname) {
      return set("fullname", Objects.requireNonNull(fullname, "fullname"));
    }

    /** The new company, at most 320 characters; empty to clear it. */
    public Builder setCompanyName(String companyName) {
      return set("company_name", Objects.requireNonNull(companyName, "companyName"));
    }

    /** The new phone numbers, 1 to 10: they replace every number. */
    public Builder setPhoneNumbers(PhoneNumber phoneNumber, PhoneNumber... morePhoneNumbers) {
      return setPhoneNumbers(Phones.listOf(phoneNumber, morePhoneNumbers));
    }

    /** {@link #setPhoneNumbers(PhoneNumber, PhoneNumber...)} with a list. */
    public Builder setPhoneNumbers(List<PhoneNumber> phoneNumbers) {
      JsonObject value = new JsonObject();
      value.add("value", Phones.toJson(Phones.copyOf(phoneNumbers)));
      update.add("phone_number_list", value);
      return this;
    }

    private Builder set(String field, String text) {
      JsonObject value = new JsonObject();
      value.addProperty("value", text);
      update.add(field, value);
      return this;
    }

    /** Builds the update. */
    public UpdateContactRequest build() {
      return new UpdateContactRequest(update.deepCopy());
    }
  }
}
