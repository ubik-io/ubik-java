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
package io.ubik.phone;

import com.google.gson.JsonObject;
import java.util.Objects;

/**
 * A phone to add with {@link Phones#add}.
 *
 * <pre>{@code
 * AddPhoneRequest.newBuilder("Front desk").build();
 * }</pre>
 */
public final class AddPhoneRequest {

  private final String description;

  private AddPhoneRequest(Builder builder) {
    this.description = builder.description;
  }

  /**
   * Starts a new phone.
   *
   * @param description the phone's description. The API removes control characters, then spaces at
   *     both ends, and refuses an empty description or one longer than 320 characters.
   */
  public static Builder newBuilder(String description) {
    return new Builder(Objects.requireNonNull(description, "description"));
  }

  /** The request body. Internal: not part of this library's API. */
  public String toJson(String orgId) {
    JsonObject json = new JsonObject();
    json.addProperty("org_id", orgId);
    json.addProperty("description", description);
    return json.toString();
  }

  /** Builds an {@link AddPhoneRequest}. */
  public static final class Builder {
    private final String description;

    private Builder(String description) {
      this.description = description;
    }

    /** Builds the request. */
    public AddPhoneRequest build() {
      return new AddPhoneRequest(this);
    }
  }
}
