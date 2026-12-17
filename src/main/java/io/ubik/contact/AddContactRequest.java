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
 * A contact to add with {@link Contacts#add}, which every member of the organization sees.
 *
 * <pre>{@code
 * AddContactRequest.newBuilder("Marie Tremblay", PhoneNumber.of("+15145550123", "Cell"))
 *     .setCompanyName("Tremblay inc.")
 *     .build();
 * }</pre>
 *
 * <p>The API checks the rest and answers 400 with the reason: an empty name, a name or company
 * over 320 characters, more than 10 numbers, a number not in E.164 format or there twice, or a
 * description over 320 characters. An empty company is allowed.
 */
public final class AddContactRequest {

  private final String fullname;
  private final String companyName;
  private final List<PhoneNumber> phoneNumbers;

  private AddContactRequest(Builder builder) {
    this.fullname = builder.fullname;
    this.companyName = builder.companyName;
    this.phoneNumbers = builder.phoneNumbers;
  }

  /**
   * Starts a contact.
   *
   * @param fullname the person's full name, 1 to 320 characters
   * @param phoneNumber its first phone number; a contact has 1 to 10
   * @param morePhoneNumbers its other phone numbers
   */
  public static Builder newBuilder(String fullname, PhoneNumber phoneNumber, PhoneNumber... morePhoneNumbers) {
    return new Builder(Objects.requireNonNull(fullname, "fullname"), Phones.listOf(phoneNumber, morePhoneNumbers));
  }

  /**
   * Starts a contact with its phone numbers in a list.
   *
   * @throws IllegalArgumentException when the list is empty: a contact has 1 to 10 numbers
   */
  public static Builder newBuilder(String fullname, List<PhoneNumber> phoneNumbers) {
    List<PhoneNumber> numbers = Phones.copyOf(phoneNumbers);
    if (numbers.isEmpty()) {
      throw new IllegalArgumentException("A contact needs at least one phone number");
    }
    return new Builder(Objects.requireNonNull(fullname, "fullname"), numbers);
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject body = new JsonObject();
    body.addProperty("org_id", orgId);
    body.addProperty("fullname", fullname);
    if (companyName != null) {
      body.addProperty("company_name", companyName);
    }
    body.add("phone_number_list", Phones.toJson(phoneNumbers));
    return body.toString();
  }

  /** Builds an {@link AddContactRequest}. */
  public static final class Builder {
    private final String fullname;
    private final List<PhoneNumber> phoneNumbers;
    private String companyName;

    private Builder(String fullname, List<PhoneNumber> phoneNumbers) {
      this.fullname = fullname;
      this.phoneNumbers = phoneNumbers;
    }

    /** The person's company, at most 320 characters. Not set, empty. */
    public Builder setCompanyName(String companyName) {
      this.companyName = Objects.requireNonNull(companyName, "companyName");
      return this;
    }

    /** Builds the request. */
    public AddContactRequest build() {
      return new AddContactRequest(this);
    }
  }
}
