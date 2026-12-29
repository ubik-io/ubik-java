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

package io.ubik.ivr;

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * A virtual receptionist to add with {@link Ivr#add}.
 *
 * <pre>{@code
 * AddIvrRequest.newBuilder("Main menu", greeting.getId(), Language.EN).build();
 * }</pre>
 */
public final class AddIvrRequest {

  private final String description;
  private final String audioFileId;
  private final Language language;
  private final String authGroupId;

  private AddIvrRequest(Builder builder) {
    this.description = builder.description;
    this.audioFileId = builder.audioFileId;
    this.language = builder.language;
    this.authGroupId = builder.authGroupId;
  }

  /**
   * Starts a new virtual receptionist.
   *
   * @param description its description, shown as its name; the API removes control characters
   *     and spaces at both ends, and refuses an empty one
   * @param audioFileId the greeting, a converted audio file of your organization (the id
   *     {@code client.audio().upload()} returns)
   * @param language the language of the messages the caller hears from it
   * @throws IllegalArgumentException when language is {@link Language#UNRECOGNIZED}
   */
  public static Builder newBuilder(String description, String audioFileId, Language language) {
    return new Builder(
        Objects.requireNonNull(description, "description"),
        Objects.requireNonNull(audioFileId, "audioFileId"),
        UpdateIvrRequest.requireKnown(language));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.addProperty("description", description);
    json.addProperty("audio_file_id", audioFileId);
    json.addProperty("language", language.getValue());
    if (authGroupId != null) {
      json.addProperty("auth_group_id", authGroupId);
    }
    return json.toString();
  }

  /** Builds an {@link AddIvrRequest}. */
  public static final class Builder {
    private final String description;
    private final String audioFileId;
    private final Language language;
    private String authGroupId;

    private Builder(String description, String audioFileId, Language language) {
      this.description = description;
      this.audioFileId = audioFileId;
      this.language = language;
    }

    /** The group that will own the virtual receptionist, by id ({@code client.groups()}). Not set, no group owns it. */
    public Builder setAuthGroupId(String authGroupId) {
      this.authGroupId = Objects.requireNonNull(authGroupId, "authGroupId");
      return this;
    }

    /** Builds the request. */
    public AddIvrRequest build() {
      return new AddIvrRequest(this);
    }
  }
}
