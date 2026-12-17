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
import io.ubik.internal.Json;
import io.ubik.org.Address;
import java.util.Objects;

/**
 * An address to check with {@link PhoneNumbers#checkEmergencyAddress}.
 *
 * <pre>{@code
 * ValidateEmergencyAddressRequest.newBuilder(address).setPhoneNumberE164("+15145550123").build();
 * }</pre>
 *
 * <p>Without a jurisdiction (the default), the address is checked as a phone
 * number's emergency address, in Canada only, as {@link PhoneNumbers#update}
 * wants it.
 */
public final class ValidateEmergencyAddressRequest {

  private final Address address;
  private final String phoneNumberE164;
  private final Jurisdiction jurisdiction;

  private ValidateEmergencyAddressRequest(Builder builder) {
    this.address = builder.address;
    this.phoneNumberE164 = builder.phoneNumberE164;
    this.jurisdiction = builder.jurisdiction;
  }

  /**
   * Starts a check of this address. line1, city, zone_code, postal_code and
   * country_code are required, and the province and postal code must be
   * valid for the country: the API refuses others with a 400.
   */
  public static Builder newBuilder(Address address) {
    return new Builder(Objects.requireNonNull(address, "address"));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.add("address", Json.GSON.toJsonTree(address));
    if (phoneNumberE164 != null) {
      json.addProperty("phone_number_e164", phoneNumberE164);
    }
    if (jurisdiction != null) {
      json.addProperty("jurisdiction", jurisdiction.getValue());
    }
    return json.toString();
  }

  /** Builds a {@link ValidateEmergencyAddressRequest}. */
  public static final class Builder {
    private final Address address;
    private String phoneNumberE164;
    private Jurisdiction jurisdiction;

    private Builder(Address address) {
      this.address = address;
    }

    /** The phone number the address is for, in E.164 format; leave it out when it doesn't exist yet. */
    public Builder setPhoneNumberE164(String phoneNumberE164) {
      this.phoneNumberE164 = Objects.requireNonNull(phoneNumberE164, "phoneNumberE164");
      return this;
    }

    /**
     * Checks the address as where a device of a Canadian subscriber is, in
     * Canada or the United States. A United States address valid this way is
     * still refused as a phone number's emergency address by {@link
     * PhoneNumbers#update}.
     */
    public Builder setJurisdiction(Jurisdiction jurisdiction) {
      this.jurisdiction = Objects.requireNonNull(jurisdiction, "jurisdiction");
      return this;
    }

    /** Builds the request. */
    public ValidateEmergencyAddressRequest build() {
      return new ValidateEmergencyAddressRequest(this);
    }
  }
}
