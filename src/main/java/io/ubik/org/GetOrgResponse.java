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

/** Your organization, as {@link Org#get()} gives it. */
public final class GetOrgResponse {

  @SerializedName("id")
  private String id;
  @SerializedName("name")
  private String name;
  @SerializedName("billing_address")
  private Address billingAddress;
  @SerializedName("currency")
  private String currency;
  @SerializedName("creation_timestamp_milli")
  private long creationTimestampMilli;
  @SerializedName("activation")
  private String activation;
  @SerializedName("suspended")
  private boolean suspended;
  @SerializedName("fax_enabled")
  private boolean faxEnabled;
  @SerializedName("fax_updated_timestamp_milli")
  private long faxUpdatedTimestampMilli;

  private GetOrgResponse() {}

  /**
   * The organization's id.
   */
  public String getId() {
    return id;
  }

  /**
   * The organization's name.
   */
  public String getName() {
    return name;
  }

  /**
   * The billing address.
   */
  public Address getBillingAddress() {
    return billingAddress;
  }

  /**
   * The currency it is billed in, from its billing address's country: CAD in Canada, USD elsewhere.
   */
  public String getCurrency() {
    return currency;
  }

  /**
   * When the organization was created, in Unix milliseconds.
   */
  public long getCreationTimestampMilli() {
    return creationTimestampMilli;
  }

  /**
   * Where the organization stands in its activation.
   *
   * <p>Activation.UNRECOGNIZED for a value this library doesn't know; getActivationValue() gives it.
   */
  public Activation getActivation() {
    return Activation.fromValue(activation);
  }

  /** The activation as the API sent it. */
  public String getActivationValue() {
    return activation;
  }

  /**
   * true while the organization is suspended. Its phones can still call 9-1-1.
   */
  public boolean getSuspended() {
    return suspended;
  }

  /**
   * true when the organization has the fax add-on.
   */
  public boolean getFaxEnabled() {
    return faxEnabled;
  }

  /**
   * When the fax add-on last changed, in Unix milliseconds; 0 when it never did.
   */
  public long getFaxUpdatedTimestampMilli() {
    return faxUpdatedTimestampMilli;
  }
}
