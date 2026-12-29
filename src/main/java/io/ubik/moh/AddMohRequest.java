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
package io.ubik.moh;

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * A music on hold to add with {@link Moh#add(AddMohRequest)}.
 *
 * <pre>{@code
 * AddMohRequest.newBuilder("Support line").build();
 * }</pre>
 */
public final class AddMohRequest {

  private final String description;
  private final String authGroupId;

  private AddMohRequest(Builder builder) {
    this.description = builder.description;
    this.authGroupId = builder.authGroupId;
  }

  /**
   * Starts a new music on hold.
   *
   * @param description its description, shown as its name; the API removes control characters and
   *     spaces at both ends, and refuses an empty one
   */
  public static Builder newBuilder(String description) {
    return new Builder(Objects.requireNonNull(description, "description"));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.addProperty("description", description);
    if (authGroupId != null) {
      json.addProperty("auth_group_id", authGroupId);
    }
    return json.toString();
  }

  /** Builds an {@link AddMohRequest}. */
  public static final class Builder {
    private final String description;
    private String authGroupId;

    private Builder(String description) {
      this.description = description;
    }

    /** The group that will own the music on hold, by id ({@code client.groups()}). Not set, no group owns it. */
    public Builder setAuthGroupId(String authGroupId) {
      this.authGroupId = Objects.requireNonNull(authGroupId, "authGroupId");
      return this;
    }

    /** Builds the request. */
    public AddMohRequest build() {
      return new AddMohRequest(this);
    }
  }
}
