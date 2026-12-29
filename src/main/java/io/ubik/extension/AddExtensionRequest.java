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

package io.ubik.extension;

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * An extension to add with {@link Extensions#add}.
 *
 * <pre>{@code
 * AddExtensionRequest.newBuilder("Sales", "4321", "America/Montreal")
 *     .setNumber(200)
 *     .build();
 * }</pre>
 */
public final class AddExtensionRequest {

  private final String description;
  private final String voicemailPassword;
  private final String timezone;
  private final Long number;
  private final String authGroupId;

  private AddExtensionRequest(Builder builder) {
    this.description = builder.description;
    this.voicemailPassword = builder.voicemailPassword;
    this.timezone = builder.timezone;
    this.number = builder.number;
    this.authGroupId = builder.authGroupId;
  }

  /**
   * Starts a new extension.
   *
   * @param description the extension's description, shown as its name; the API removes spaces at
   *     both ends and refuses an empty one
   * @param voicemailPassword the mailbox password, a number of at least 4 digits
   * @param timezone the time zone of the business hours and holidays, an IANA name
   *     (America/Montreal)
   */
  public static Builder newBuilder(String description, String voicemailPassword, String timezone) {
    return new Builder(
        Objects.requireNonNull(description, "description"),
        Objects.requireNonNull(voicemailPassword, "voicemailPassword"),
        Objects.requireNonNull(timezone, "timezone"));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    if (number != null) {
      json.addProperty("number", number);
    }
    json.addProperty("description", description);
    json.addProperty("voicemail_password", voicemailPassword);
    json.addProperty("timezone", timezone);
    if (authGroupId != null) {
      json.addProperty("auth_group_id", authGroupId);
    }
    return json.toString();
  }

  /** Builds an {@link AddExtensionRequest}. */
  public static final class Builder {
    private final String description;
    private final String voicemailPassword;
    private final String timezone;
    private Long number;
    private String authGroupId;

    private Builder(String description, String voicemailPassword, String timezone) {
      this.description = description;
      this.voicemailPassword = voicemailPassword;
      this.timezone = timezone;
    }

    /**
     * The extension's number, unique in your organization, from 0 to
     * 999999999. Not set, the API uses 0.
     */
    public Builder setNumber(long number) {
      this.number = number;
      return this;
    }

    /** The group that will own the extension, by id ({@code client.groups()}). Not set, no group owns it. */
    public Builder setAuthGroupId(String authGroupId) {
      this.authGroupId = Objects.requireNonNull(authGroupId, "authGroupId");
      return this;
    }

    /** Builds the request. */
    public AddExtensionRequest build() {
      return new AddExtensionRequest(this);
    }
  }
}
