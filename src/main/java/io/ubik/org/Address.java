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
package io.ubik.org;

import com.google.gson.annotations.SerializedName;
import java.util.Objects;

/**
 * An address: an organization's billing address, a phone's 9-1-1 address, or a phone number's
 * emergency address. Build one with {@link #newBuilder()}.
 */
public final class Address {

  @SerializedName("line1")
  private String line1;
  @SerializedName("line2")
  private String line2;
  @SerializedName("city")
  private String city;
  @SerializedName("zone_code")
  private String zoneCode;
  @SerializedName("postal_code")
  private String postalCode;
  @SerializedName("country_code")
  private String countryCode;

  private Address() {}

  /** Starts a new address. The API checks it when it gets it. */
  public static Builder newBuilder() {
    return new Builder();
  }

  /** Builds an {@link Address}. Every part is "" until set. */
  public static final class Builder {
    private String line1 = "";
    private String line2 = "";
    private String city = "";
    private String zoneCode = "";
    private String postalCode = "";
    private String countryCode = "";

    private Builder() {}

    /** The street address. */
    public Builder setLine1(String line1) {
      this.line1 = Objects.requireNonNull(line1, "line1");
      return this;
    }

    /** The suite or unit; "" (the default) when there is none. */
    public Builder setLine2(String line2) {
      this.line2 = Objects.requireNonNull(line2, "line2");
      return this;
    }

    /** The city. */
    public Builder setCity(String city) {
      this.city = Objects.requireNonNull(city, "city");
      return this;
    }

    /** The province or state code (QC). */
    public Builder setZoneCode(String zoneCode) {
      this.zoneCode = Objects.requireNonNull(zoneCode, "zoneCode");
      return this;
    }

    /** The postal or ZIP code. */
    public Builder setPostalCode(String postalCode) {
      this.postalCode = Objects.requireNonNull(postalCode, "postalCode");
      return this;
    }

    /** The two-letter country code (CA). */
    public Builder setCountryCode(String countryCode) {
      this.countryCode = Objects.requireNonNull(countryCode, "countryCode");
      return this;
    }

    /** Builds the address. */
    public Address build() {
      Address address = new Address();
      address.line1 = line1;
      address.line2 = line2;
      address.city = city;
      address.zoneCode = zoneCode;
      address.postalCode = postalCode;
      address.countryCode = countryCode;
      return address;
    }
  }

  /**
   * The street address.
   */
  public String getLine1() {
    return line1;
  }

  /**
   * The suite or unit; "" when there is none.
   */
  public String getLine2() {
    return line2;
  }

  /**
   * The city.
   */
  public String getCity() {
    return city;
  }

  /**
   * The province or state code (QC).
   */
  public String getZoneCode() {
    return zoneCode;
  }

  /**
   * The postal or ZIP code.
   */
  public String getPostalCode() {
    return postalCode;
  }

  /**
   * The two-letter country code (CA).
   */
  public String getCountryCode() {
    return countryCode;
  }
}
